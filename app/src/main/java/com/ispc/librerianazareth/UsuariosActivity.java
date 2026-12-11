package com.ispc.librerianazareth;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.ispc.librerianazareth.adapter.UsuarioAdapter;
import com.ispc.librerianazareth.data.RetrofitClient;
import com.ispc.librerianazareth.data.model.Usuario;
import com.ispc.librerianazareth.data.model.UsuarioResponse;
import com.ispc.librerianazareth.security.AuditLogger;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class UsuariosActivity extends BaseActivity
        implements UsuarioAdapter.OnUsuarioClickListener {

    private EditText etBuscarUsuario;
    private RecyclerView rvUsuarios;
    private UsuarioAdapter adapter;
    private ProgressBar progressBar;
    private TextView tvEstado;

    // Lista completa recibida desde la API
    private final List<Usuario> todosLosUsuarios = new ArrayList<>();

    // Para esperar 500 ms antes de realizar la búsqueda
    private final Handler searchHandler =
            new Handler(Looper.getMainLooper());

    private Runnable searchRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_usuarios);

        // Navegación inferior
        setupBottomNavigation(0);

        // Referencias de la pantalla
        etBuscarUsuario = findViewById(R.id.etBuscarUsuario);
        rvUsuarios = findViewById(R.id.rvUsuarios);
        progressBar = findViewById(R.id.progressBarUsuarios);
        tvEstado = findViewById(R.id.tvEstadoUsuarios);

        // Configurar RecyclerView
        adapter = new UsuarioAdapter(this);

        rvUsuarios.setLayoutManager(
                new LinearLayoutManager(this)
        );

        rvUsuarios.setAdapter(adapter);

        // ==========================================
        // BÚSQUEDA POR NOMBRE
        // ==========================================

        etBuscarUsuario.addTextChangedListener(
                new TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after) {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count) {

                        if (searchRunnable != null) {
                            searchHandler.removeCallbacks(
                                    searchRunnable
                            );
                        }

                        searchRunnable = () -> {

                            String texto =
                                    s.toString()
                                            .trim()
                                            .toLowerCase();

                            filtrarUsuarios(texto);
                        };

                        searchHandler.postDelayed(
                                searchRunnable,
                                300
                        );
                    }

                    @Override
                    public void afterTextChanged(
                            Editable s) {
                    }
                }
        );

        // ==========================================
        // BOTÓN AGREGAR USUARIO
        // ==========================================

        findViewById(R.id.fabAgregarUsuario)
                .setOnClickListener(v -> {

                    Intent intent = new Intent(
                            UsuariosActivity.this,
                            FormularioUsuarioActivity.class
                    );

                    startActivity(intent);
                });

        // Cargar usuarios al entrar
        cargarUsuarios();
    }

    // ==============================================
    // RECARGAR AL VOLVER DEL FORMULARIO
    // ==============================================

    @Override
    protected void onResume() {
        super.onResume();

        cargarUsuarios();
    }

    // ==============================================
    // OBTENER USUARIOS DESDE LA API
    // ==============================================


    private void cargarUsuarios() {
        progressBar.setVisibility(View.VISIBLE);
        tvEstado.setVisibility(View.GONE);

        todosLosUsuarios.clear();

        cargarPaginaUsuarios(
                RetrofitClient.getApi(this)
                        .getUsuarios()
        );
    }

    private void cargarPaginaUsuarios(
            Call<UsuarioResponse> llamada) {

        llamada.enqueue(new Callback<UsuarioResponse>() {

            @Override
            public void onResponse(
                    Call<UsuarioResponse> call,
                    Response<UsuarioResponse> response) {

                if (!response.isSuccessful()
                        || response.body() == null) {

                    progressBar.setVisibility(View.GONE);

                    if (response.code() == 401) {
                        Toast.makeText(
                                UsuariosActivity.this,
                                R.string.msj_sesion_expirada,
                                Toast.LENGTH_SHORT
                        ).show();
                        AuditLogger.log(
                                AuditLogger.Action.SESION_INVALIDADA,
                                "usuarios",
                                AuditLogger.Result.ERROR,
                                "HTTP 401 al listar usuarios"
                        );

                    } else if (response.code() == 403) {
                        tvEstado.setText(
                                R.string.msj_sin_permiso_gestionar_usuarios
                        );
                        tvEstado.setVisibility(View.VISIBLE);
                        AuditLogger.log(
                                AuditLogger.Action.ACCESO_DENEGADO,
                                "usuarios",
                                AuditLogger.Result.DENEGADO,
                                "HTTP 403 al listar usuarios"
                        );

                    } else {
                        tvEstado.setText(
                                getString(
                                        R.string.msj_error_cargar_usuarios_codigo,
                                        response.code()
                                )
                        );
                        tvEstado.setVisibility(View.VISIBLE);
                        AuditLogger.log(
                                AuditLogger.Action.ERROR_SERVIDOR,
                                "usuarios",
                                AuditLogger.Result.ERROR,
                                "HTTP " + response.code() + " al listar usuarios"
                        );
                    }
                    return;
                }

                UsuarioResponse pagina = response.body();

                if (pagina.getResults() != null) {
                    todosLosUsuarios.addAll(pagina.getResults());
                }

                String siguiente = pagina.getNext();

                if (siguiente != null && !siguiente.isEmpty()) {

                    cargarPaginaUsuarios(
                            RetrofitClient.getApi(UsuariosActivity.this)
                                    .getUsuariosPagina(siguiente)
                    );

                } else {
                    progressBar.setVisibility(View.GONE);

                    adapter.setUsuarios(
                            new ArrayList<>(todosLosUsuarios)
                    );

                    android.util.Log.d(
                            "USUARIOS_API",
                            "Total de usuarios: " + todosLosUsuarios.size()
                    );

                    if (todosLosUsuarios.isEmpty()) {
                        tvEstado.setText(
                                getString(R.string.msj_sin_usuarios)
                        );
                        tvEstado.setVisibility(View.VISIBLE);
                    } else {
                        tvEstado.setVisibility(View.GONE);
                    }
                }
            }

            @Override
            public void onFailure(
                    Call<UsuarioResponse> call,
                    Throwable t) {

                progressBar.setVisibility(View.GONE);

                tvEstado.setText(
                        getString(
                                R.string.msj_error_conexion_detalle,
                                t.getMessage()
                        )
                );
                tvEstado.setVisibility(View.VISIBLE);

                android.util.Log.e(
                        "USUARIOS_API",
                        "Error al cargar usuarios",
                        t
                );
                AuditLogger.log(
                        AuditLogger.Action.ERROR_SERVIDOR,
                        "usuarios",
                        AuditLogger.Result.ERROR,
                        "red al listar usuarios: " + t.getMessage()
                );
            }
        });
    }

    // ==============================================
    // FILTRAR USUARIOS POR NOMBRE
    // ==============================================

    private void filtrarUsuarios(String texto) {

        // Si no escribió nada, mostrar todos
        if (texto.isEmpty()) {

            adapter.setUsuarios(
                    new ArrayList<>(
                            todosLosUsuarios
                    )
            );

            if (todosLosUsuarios.isEmpty()) {

                tvEstado.setText(
                        getString(R.string.msj_sin_usuarios)
                );

                tvEstado.setVisibility(
                        View.VISIBLE
                );

            } else {

                tvEstado.setVisibility(
                        View.GONE
                );
            }

            return;
        }

        // Lista filtrada
        List<Usuario> usuariosFiltrados =
                new ArrayList<>();

        for (Usuario usuario : todosLosUsuarios) {

            String nombre =
                    usuario.getUsername();

            if (nombre != null
                    && nombre
                    .toLowerCase()
                    .contains(texto)) {

                usuariosFiltrados.add(usuario);
            }
        }

        // Mostrar resultado
        adapter.setUsuarios(
                usuariosFiltrados
        );

        if (usuariosFiltrados.isEmpty()) {

            tvEstado.setText(
                    getString(R.string.msj_sin_usuarios)
            );

            tvEstado.setVisibility(
                    View.VISIBLE
            );

        } else {

            tvEstado.setVisibility(
                    View.GONE
            );
        }
    }

    // ==============================================
    // EDITAR USUARIO
    // ==============================================

    @Override
    public void onEditar(Usuario usuario) {

        Intent intent = new Intent(
                this,
                FormularioUsuarioActivity.class
        );

        intent.putExtra("modo_edicion", true);
        intent.putExtra("usuario_id", usuario.getId());
        intent.putExtra("username_usuario", usuario.getUsername());
        intent.putExtra("nombre_usuario", usuario.getNombre());
        intent.putExtra("apellido_usuario", usuario.getApellido());
        intent.putExtra("correo_usuario", usuario.getEmail());
        intent.putExtra("rol_usuario", usuario.getRole());

        startActivity(intent);
    }

    // ==============================================
    // ELIMINAR USUARIO
    // ==============================================

    @Override
    public void onEliminar(Usuario usuario) {

        new AlertDialog.Builder(this)

                .setTitle(R.string.dialog_eliminar_usuario_titulo)

                .setMessage(
                        getString(R.string.dialog_eliminar_usuario_msg, usuario.getUsername())
                )

                .setPositiveButton(
                        R.string.eliminar,
                        (dialog, which) -> {

                            RetrofitClient
                                    .getApi(this)
                                    .eliminarUsuario(
                                            usuario.getId()
                                    )
                                    .enqueue(
                                            new Callback<Void>() {

                                                @Override
                                                public void onResponse(
                                                        Call<Void> call,
                                                        Response<Void> response) {

                                                    if (response.isSuccessful()) {

                                                        Toast.makeText(
                                                                UsuariosActivity.this,
                                                                R.string.msj_usuario_eliminado,
                                                                Toast.LENGTH_SHORT
                                                        ).show();

                                                        AuditLogger.log(
                                                                AuditLogger.Action.USUARIO_ELIMINADO,
                                                                "usuarios/" + usuario.getId(),
                                                                AuditLogger.Result.EXITO,
                                                                "username=" + usuario.getUsername()
                                                        );

                                                        cargarUsuarios();

                                                    } else {

                                                        Toast.makeText(
                                                                UsuariosActivity.this,
                                                                getString(R.string.msj_error_eliminar_usuario_codigo, response.code()),
                                                                Toast.LENGTH_SHORT
                                                        ).show();

                                                        AuditLogger.log(
                                                                response.code() == 403
                                                                        ? AuditLogger.Action.ACCESO_DENEGADO
                                                                        : AuditLogger.Action.ERROR_SERVIDOR,
                                                                "usuarios/" + usuario.getId(),
                                                                response.code() == 403
                                                                        ? AuditLogger.Result.DENEGADO
                                                                        : AuditLogger.Result.ERROR,
                                                                "HTTP " + response.code() + " al eliminar usuario"
                                                        );
                                                    }
                                                }

                                                @Override
                                                public void onFailure(
                                                        Call<Void> call,
                                                        Throwable t) {

                                                    Toast.makeText(
                                                            UsuariosActivity.this,
                                                            R.string.msj_error_conexion,
                                                            Toast.LENGTH_SHORT
                                                    ).show();

                                                    AuditLogger.log(
                                                            AuditLogger.Action.ERROR_SERVIDOR,
                                                            "usuarios/" + usuario.getId(),
                                                            AuditLogger.Result.ERROR,
                                                            "red al eliminar usuario: " + t.getMessage()
                                                    );
                                                }
                                            }
                                    );
                        }
                )

                .setNegativeButton(
                        R.string.cancelar,
                        null
                )

                .show();
    }
    private void cargarTodasLasPaginas(String url) {
        RetrofitClient.getApi(this)
                .getUsuariosPagina(url)
                .enqueue(new Callback<UsuarioResponse>() {

                    @Override
                    public void onResponse(
                            Call<UsuarioResponse> call,
                            Response<UsuarioResponse> response) {

                        if (response.isSuccessful()
                                && response.body() != null) {

                            UsuarioResponse pagina = response.body();

                            if (pagina.getResults() != null) {
                                todosLosUsuarios.addAll(
                                        pagina.getResults()
                                );
                            }

                            if (pagina.getNext() != null
                                    && !pagina.getNext().isEmpty()) {

                                cargarTodasLasPaginas(
                                        pagina.getNext()
                                );

                            } else {
                                adapter.setUsuarios(
                                        new ArrayList<>(todosLosUsuarios)
                                );

                                android.util.Log.d(
                                        "USUARIOS_API",
                                        "Total de usuarios: "
                                                + todosLosUsuarios.size()
                                );
                            }

                        } else {
                            android.util.Log.e(
                                    "USUARIOS_API",
                                    "Error al cargar página: "
                                            + response.code()
                            );
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<UsuarioResponse> call,
                            Throwable t) {

                        android.util.Log.e(
                                "USUARIOS_API",
                                "Error de conexión al cargar usuarios",
                                t
                        );
                    }
                });
    }

}