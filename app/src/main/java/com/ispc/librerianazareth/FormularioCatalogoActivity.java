package com.ispc.librerianazareth;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.ispc.librerianazareth.data.RetrofitClient;
import com.ispc.librerianazareth.data.model.Pagina;
import com.ispc.librerianazareth.data.model.Producto;
import com.ispc.librerianazareth.data.model.Rubro;
import com.ispc.librerianazareth.security.AuditLogger;
import com.ispc.librerianazareth.security.SqlInjectionValidator;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class FormularioCatalogoActivity extends BaseActivity {

    private EditText etNombre, etDescripcion, etCodigoBarras, etMarca, etPrecioCosto, etPrecioVenta, etStock;
    private Spinner spinnerRubro;
    private Button btnGuardar, btnCancelar;
    private ImageView ivEscanearCodigoProducto;
    private TextView tvErrorFormulario;

    private boolean modoEdicion = false;
    private int productoId = -1;

    private List<Rubro> rubrosList = new ArrayList<>();
    private String errorRubros = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_formulario_catalogo);

        setupBottomNavigation(0);

        etNombre = findViewById(R.id.etNombre);
        etDescripcion = findViewById(R.id.etDescripcion);
        etCodigoBarras = findViewById(R.id.etCodigoBarras);
        etMarca = findViewById(R.id.etMarca);
        etPrecioCosto = findViewById(R.id.etPrecioCosto);
        etPrecioVenta = findViewById(R.id.etPrecioVenta);
        etStock = findViewById(R.id.etStock);
        spinnerRubro = findViewById(R.id.spinnerRubro);
        btnGuardar = findViewById(R.id.btnGuardar);
        btnCancelar = findViewById(R.id.btnCancelar);
        ivEscanearCodigoProducto = findViewById(R.id.ivEscanearCodigoProducto);
        tvErrorFormulario = findViewById(R.id.tvErrorFormulario);

        ivEscanearCodigoProducto.setOnClickListener(v -> iniciarEscaner());

        btnCancelar.setOnClickListener(v -> finish());

        // Verificar modo edición
        modoEdicion = getIntent().getBooleanExtra("modo_edicion", false);
        if (modoEdicion) {
            productoId = getIntent().getIntExtra("producto_id", -1);
            etNombre.setText(getIntent().getStringExtra("nombre"));
            etDescripcion.setText(getIntent().getStringExtra("descripcion"));
            etCodigoBarras.setText(getIntent().getStringExtra("codigo_barras"));
            etPrecioCosto.setText(String.valueOf(getIntent().getDoubleExtra("precio_costo", 0)));
            etPrecioVenta.setText(String.valueOf(getIntent().getDoubleExtra("precio_venta", 0)));
            etStock.setText(String.valueOf(getIntent().getIntExtra("stock", 0)));

            // Precargar el nombre de la marca
            String marcaNombre = getIntent().getStringExtra("marca_nombre");
            if (marcaNombre != null) {
                etMarca.setText(marcaNombre);
            }
        }

        btnGuardar.setOnClickListener(v -> guardarProducto());

        // Cargar rubros (solo rubros)
        cargarRubros();
    }

    private void cargarRubros() {
        RetrofitClient.getApi(this).getRubros().enqueue(new Callback<Pagina<Rubro>>() {
            @Override
            public void onResponse(Call<Pagina<Rubro>> call, Response<Pagina<Rubro>> response) {
                if (response.isSuccessful() && response.body() != null
                        && response.body().getResults() != null) {
                    rubrosList = response.body().getResults();
                    errorRubros = null;
                    List<String> rubroNombres = new ArrayList<>();
                    rubroNombres.add(getString(R.string.spinner_seleccionar_rubro));
                    for (Rubro r : rubrosList) {
                        rubroNombres.add(r.getNombre());
                    }
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(
                            FormularioCatalogoActivity.this,
                            android.R.layout.simple_spinner_dropdown_item,
                            rubroNombres
                    );
                    spinnerRubro.setAdapter(adapter);

                    if (modoEdicion) {
                        int rubroId = getIntent().getIntExtra("rubro", -1);
                        for (int i = 0; i < rubrosList.size(); i++) {
                            if (rubrosList.get(i).getId() == rubroId) {
                                spinnerRubro.setSelection(i + 1);
                                break;
                            }
                        }
                    }
                } else {
                    errorRubros = mensajeError(response);
                    mostrarErrorRubros();
                }
            }

            @Override
            public void onFailure(Call<Pagina<Rubro>> call, Throwable t) {
                errorRubros = getString(R.string.msj_sin_conexion);
                mostrarErrorRubros();
            }
        });
    }

    private void mostrarErrorRubros() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                new String[]{getString(R.string.msj_no_se_pudieron_cargar_rubros)}
        );
        spinnerRubro.setAdapter(adapter);
        mostrarError(errorRubros);
    }

    private void mostrarError(String mensaje) {
        tvErrorFormulario.setText(mensaje);
        tvErrorFormulario.setVisibility(TextView.VISIBLE);
        BaseActivity.desplazarAlMensaje(tvErrorFormulario);
    }

    private void ocultarError() {
        tvErrorFormulario.setVisibility(TextView.GONE);
        BaseActivity.limpiarBordesError(etNombre, etDescripcion, etCodigoBarras, etMarca,
                etPrecioCosto, etPrecioVenta, etStock);
    }

    private void guardarProducto() {
        String nombre = etNombre.getText().toString().trim();
        String descripcion = etDescripcion.getText().toString().trim();
        String codigoBarras = etCodigoBarras.getText().toString().trim();
        String marcaNombre = etMarca.getText().toString().trim();
        String precioCostoStr = etPrecioCosto.getText().toString().trim();
        String precioVentaStr = etPrecioVenta.getText().toString().trim();
        String stockStr = etStock.getText().toString().trim();

        ocultarError();

        if (SqlInjectionValidator.containsSqlInjection(nombre)) {
            BaseActivity.marcarBordeError(etNombre);
            mostrarError(getString(R.string.error_caracteres_no_permitidos));
            etNombre.requestFocus();
            return;
        }

        if (SqlInjectionValidator.containsSqlInjection(descripcion)) {
            BaseActivity.marcarBordeError(etDescripcion);
            mostrarError(getString(R.string.error_caracteres_no_permitidos));
            etDescripcion.requestFocus();
            return;
        }

        if (SqlInjectionValidator.containsSqlInjection(codigoBarras)) {
            BaseActivity.marcarBordeError(etCodigoBarras);
            mostrarError(getString(R.string.error_caracteres_no_permitidos));
            etCodigoBarras.requestFocus();
            return;
        }

        if (SqlInjectionValidator.containsSqlInjection(marcaNombre)) {
            BaseActivity.marcarBordeError(etMarca);
            mostrarError(getString(R.string.error_caracteres_no_permitidos));
            etMarca.requestFocus();
            return;
        }

        // Validaciones
        if (TextUtils.isEmpty(nombre)) {
            BaseActivity.marcarBordeError(etNombre);
            mostrarError(getString(R.string.error_nombre_producto));
            etNombre.requestFocus();
            return;
        }

        if (nombre.length() < 3) {
            BaseActivity.marcarBordeError(etNombre);
            mostrarError(getString(R.string.error_minimo_3));
            etNombre.requestFocus();
            return;
        }

        if (nombre.length() > 100) {
            BaseActivity.marcarBordeError(etNombre);
            mostrarError(getString(R.string.error_nombre_muy_largo));
            etNombre.requestFocus();
            return;
        }

        if (!nombre.matches("^[\\p{L}\\p{M}0-9][\\p{L}\\p{M}0-9 .,'()\\-]*$")) {
            BaseActivity.marcarBordeError(etNombre);
            mostrarError(getString(R.string.error_nombre_caracteres_invalidos));
            etNombre.requestFocus();
            return;
        }

        if (!TextUtils.isEmpty(descripcion) && descripcion.length() < 3) {
            BaseActivity.marcarBordeError(etDescripcion);
            mostrarError(getString(R.string.error_minimo_3));
            etDescripcion.requestFocus();
            return;
        }

        if (!TextUtils.isEmpty(marcaNombre) && marcaNombre.length() < 3) {
            BaseActivity.marcarBordeError(etMarca);
            mostrarError(getString(R.string.error_minimo_3));
            etMarca.requestFocus();
            return;
        }

        if (spinnerRubro.getSelectedItemPosition() == 0) {
            mostrarError(getString(R.string.msj_seleccionar_rubro));
            return;
        }

        if (TextUtils.isEmpty(precioCostoStr)) {
            BaseActivity.marcarBordeError(etPrecioCosto);
            mostrarError(getString(R.string.error_precio_costo));
            etPrecioCosto.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(precioVentaStr)) {
            BaseActivity.marcarBordeError(etPrecioVenta);
            mostrarError(getString(R.string.error_precio_venta));
            etPrecioVenta.requestFocus();
            return;
        }

        double precioCosto;
        double precioVenta;
        try {
            precioCosto = Double.parseDouble(precioCostoStr.replace(",", "."));
            precioVenta = Double.parseDouble(precioVentaStr.replace(",", "."));
        } catch (NumberFormatException e) {
            BaseActivity.marcarBordeError(etPrecioCosto);
            BaseActivity.marcarBordeError(etPrecioVenta);
            mostrarError(getString(R.string.msj_precios_invalidos));
            return;
        }

        if (precioVenta <= 0) {
            BaseActivity.marcarBordeError(etPrecioVenta);
            mostrarError(getString(R.string.error_precio_venta_mayor_cero));
            etPrecioVenta.requestFocus();
            return;
        }

        if (precioVenta < precioCosto) {
            BaseActivity.marcarBordeError(etPrecioVenta);
            mostrarError(getString(R.string.error_precio_venta_menor_costo));
            etPrecioVenta.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(stockStr)) {
            BaseActivity.marcarBordeError(etStock);
            mostrarError(getString(R.string.error_stock));
            etStock.requestFocus();
            return;
        }

        int stock;
        try {
            stock = Integer.parseInt(stockStr);
        } catch (NumberFormatException e) {
            BaseActivity.marcarBordeError(etStock);
            mostrarError(getString(R.string.error_stock_entero));
            etStock.requestFocus();
            return;
        }

        if (stock < 0) {
            BaseActivity.marcarBordeError(etStock);
            mostrarError(getString(R.string.error_stock_negativo));
            etStock.requestFocus();
            return;
        }

        if (rubrosList.isEmpty()) {
            mostrarError(errorRubros != null
                    ? errorRubros
                    : getString(R.string.msj_error_rubros_reintentar));
            return;
        }

        int rubroId = -1;
        if (spinnerRubro.getSelectedItemPosition() > 0
                && spinnerRubro.getSelectedItemPosition() <= rubrosList.size()) {
            rubroId = rubrosList.get(spinnerRubro.getSelectedItemPosition() - 1).getId();
        }

        // Armamos el producto
        Producto producto = new Producto(
                nombre,
                descripcion,
                // Código de barras OPCIONAL: si está vacío se envía null (se omite del
                // JSON) para que el backend no lo exija ni lo compare como cadena vacía.
                codigoBarras.isEmpty() ? null : codigoBarras,
                rubroId,
                -1,                 // sin marca por ID (el backend resuelve por marca_nombre_input)
                precioCosto,
                precioVenta,
                stock
        );
        // Campo de ESCRITURA: el backend crea/encuentra la marca por este nombre
        producto.setMarcaNombreInput(marcaNombre);

        btnGuardar.setEnabled(false);

        if (modoEdicion && productoId != -1) {
            RetrofitClient.getApi(this).actualizarProducto(productoId, producto)
                    .enqueue(new Callback<Producto>() {
                        @Override
                        public void onResponse(Call<Producto> call, Response<Producto> response) {
                            btnGuardar.setEnabled(true);
                            if (response.isSuccessful()) {
                                Toast.makeText(FormularioCatalogoActivity.this, R.string.msj_producto_actualizado, Toast.LENGTH_SHORT).show();
                                AuditLogger.log(
                                        AuditLogger.Action.PRODUCTO_MODIFICADO,
                                        "productos/" + productoId,
                                        AuditLogger.Result.EXITO,
                                        "nombre=" + producto.getNombre()
                                );
                                finish();
                            } else {
                                Toast.makeText(FormularioCatalogoActivity.this, mensajeError(response), Toast.LENGTH_LONG).show();
                                AuditLogger.log(
                                        response.code() == 403
                                                ? AuditLogger.Action.ACCESO_DENEGADO
                                                : AuditLogger.Action.ERROR_SERVIDOR,
                                        "productos/" + productoId,
                                        response.code() == 403
                                                ? AuditLogger.Result.DENEGADO
                                                : AuditLogger.Result.ERROR,
                                        "HTTP " + response.code() + " al modificar producto"
                                );
                            }
                        }

                        @Override
                        public void onFailure(Call<Producto> call, Throwable t) {
                            btnGuardar.setEnabled(true);
                            Toast.makeText(FormularioCatalogoActivity.this, getString(R.string.msj_error_conexion_detalle, t.getMessage()), Toast.LENGTH_LONG).show();
                            AuditLogger.log(
                                    AuditLogger.Action.ERROR_SERVIDOR,
                                    "productos/" + productoId,
                                    AuditLogger.Result.ERROR,
                                    "red al modificar producto: " + t.getMessage()
                            );
                        }
                    });
        } else {
            RetrofitClient.getApi(this).crearProducto(producto)
                    .enqueue(new Callback<Producto>() {
                        @Override
                        public void onResponse(Call<Producto> call, Response<Producto> response) {
                            btnGuardar.setEnabled(true);
                            if (response.isSuccessful()) {
                                Toast.makeText(FormularioCatalogoActivity.this, R.string.msj_producto_creado, Toast.LENGTH_SHORT).show();
                                AuditLogger.log(
                                        AuditLogger.Action.PRODUCTO_CREADO,
                                        "productos",
                                        AuditLogger.Result.EXITO,
                                        "nombre=" + producto.getNombre()
                                );
                                finish();
                            } else {
                                Toast.makeText(FormularioCatalogoActivity.this, mensajeError(response), Toast.LENGTH_LONG).show();
                                AuditLogger.log(
                                        response.code() == 403
                                                ? AuditLogger.Action.ACCESO_DENEGADO
                                                : AuditLogger.Action.ERROR_SERVIDOR,
                                        "productos",
                                        response.code() == 403
                                                ? AuditLogger.Result.DENEGADO
                                                : AuditLogger.Result.ERROR,
                                        "HTTP " + response.code() + " al crear producto"
                                );
                            }
                        }

                        @Override
                        public void onFailure(Call<Producto> call, Throwable t) {
                            btnGuardar.setEnabled(true);
                            Toast.makeText(FormularioCatalogoActivity.this, getString(R.string.msj_error_conexion_detalle, t.getMessage()), Toast.LENGTH_LONG).show();
                            AuditLogger.log(
                                    AuditLogger.Action.ERROR_SERVIDOR,
                                    "productos",
                                    AuditLogger.Result.ERROR,
                                    "red al crear producto: " + t.getMessage()
                            );
                        }
                    });
        }
    }

    private String mensajeError(Response<?> response) {
        int code = response.code();
        if (code == 401) return getString(R.string.msj_sesion_expirada_larga);
        if (code == 403) return getString(R.string.msj_sin_permiso_modificar_producto);
        if (code == 404) return getString(R.string.msj_producto_no_encontrado);
        if (code == 400) {
            String detalle = "";
            try {
                if (response.errorBody() != null) {
                    detalle = response.errorBody().string();
                }
            } catch (Exception ignored) {
            }
            detalle = detalle.replaceAll("[\\[\\]\"]", "")
                    .replace("{", "")
                    .replace("}", "")
                    .replace("detail:", "")
                    .trim();
            if (detalle.isEmpty()) {
                return getString(R.string.msj_datos_invalidos);
            }
            return getString(R.string.msj_datos_invalidos_detalle, detalle);
        }
        return getString(R.string.msj_error_servidor_codigo, code);
    }

    private void iniciarEscaner() {
        IntentIntegrator integrator = new IntentIntegrator(this);
        integrator.setDesiredBarcodeFormats(IntentIntegrator.ONE_D_CODE_TYPES);
        integrator.setPrompt(getString(R.string.escanear_prompt_producto));
        integrator.setBeepEnabled(true);
        integrator.setOrientationLocked(true);
        integrator.setCaptureActivity(CaptureActivityPortrait.class);
        integrator.initiateScan();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (result != null) {
            if (result.getContents() == null) {
                Toast.makeText(this, R.string.msj_escaneo_cancelado, Toast.LENGTH_SHORT).show();
            } else {
                String codigo = result.getContents();
                etCodigoBarras.setText(codigo);
                etCodigoBarras.setSelection(codigo.length());
            }
        } else {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }
}