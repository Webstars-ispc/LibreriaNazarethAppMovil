package com.ispc.librerianazareth;

import android.content.Intent;
import android.os.Bundle;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.ispc.librerianazareth.data.RetrofitClient;
import com.ispc.librerianazareth.data.local.TokenManager;
import com.ispc.librerianazareth.data.repository.AuthRepository;
import com.ispc.librerianazareth.security.AuditLogger;
import com.ispc.librerianazareth.ui.login.LoginValidator;
import com.ispc.librerianazareth.ui.login.LoginViewModel;
import com.ispc.librerianazareth.ui.login.LoginViewModelFactory;

public class LoginActivity extends AppCompatActivity {

    private EditText etUsuario, etPassword;
    private View contenedorPassword;
    private ImageView ivMostrarPassword;
    private Button btnLogin;
    private TextView tvIrAlRegistro;
    private TextView tvErrorLogin;
    private TokenManager tokenManager;
    private LoginViewModel viewModel;

    private boolean passwordVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etUsuario         = findViewById(R.id.etUsuario);
        etPassword        = findViewById(R.id.etPassword);
        contenedorPassword = findViewById(R.id.contenedorPassword);
        ivMostrarPassword = findViewById(R.id.ivMostrarPassword);
        btnLogin          = findViewById(R.id.btnLogin);
        tvIrAlRegistro    = findViewById(R.id.tvIrAlRegistro);
        tvErrorLogin      = findViewById(R.id.tvErrorLogin);
        tokenManager      = new TokenManager(this);

        // Inyección de dependencias: repositorio (api) -> ViewModel
        AuthRepository repository = new AuthRepository(RetrofitClient.getApi(this));
        viewModel = new ViewModelProvider(this, new LoginViewModelFactory(repository))
                .get(LoginViewModel.class);

        String emailPrellenado = getIntent().getStringExtra("EXTRA_EMAIL");
        if (emailPrellenado != null && !emailPrellenado.isEmpty()) {
            etUsuario.setText(emailPrellenado);
        }

        btnLogin.setOnClickListener(v -> intentarLogin());

        // Ir a la pantalla de registro
        tvIrAlRegistro.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegistroActivity.class);
            startActivity(intent);
        });

        // Mostrar/ocultar contraseña
        ivMostrarPassword.setOnClickListener(v -> togglePasswordVisibility());

        observarEstado();
    }

    private void togglePasswordVisibility() {
        if (passwordVisible) {
            // Ocultar
            etPassword.setTransformationMethod(PasswordTransformationMethod.getInstance());
            ivMostrarPassword.setImageResource(R.drawable.ic_ojo_cerrado);
            passwordVisible = false;
        } else {
            // Mostrar
            etPassword.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
            ivMostrarPassword.setImageResource(R.drawable.ic_ojo_abierto);
            passwordVisible = true;
        }
        // Mover el cursor al final del texto para que no se resetee
        etPassword.setSelection(etPassword.getText().length());
    }

    private void observarEstado() {
        viewModel.getState().observe(this, state -> {
            switch (state.status) {
                case LOADING:
                    ocultarError();
                    btnLogin.setEnabled(false);
                    btnLogin.setText(R.string.btn_ingresando);
                    break;

                case SUCCESS:
                    tokenManager.saveTokens(state.accessToken, state.refreshToken);
                    tokenManager.saveUsername(state.username);
                    tokenManager.saveRole(state.role);

                    AuditLogger.log(
                            AuditLogger.Action.LOGIN_EXITO,
                            "auth/login",
                            AuditLogger.Result.EXITO,
                            "usuario=" + state.username + " | rol=" + state.role
                    );

                    Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                    intent.putExtra("EXTRA_USUARIO", state.username);
                    startActivity(intent);
                    finish();
                    break;

                case ERROR:
                    restaurarBoton();
                    mostrarError(state.message);
                    AuditLogger.log(
                            AuditLogger.Action.LOGIN_FALLO,
                            "auth/login",
                            AuditLogger.Result.ERROR,
                            "email=" + etUsuario.getText().toString().trim()
                                    + " | " + state.message
                    );
                    break;

                case IDLE:
                default:
                    break;
            }
        });
    }

    private void intentarLogin() {
        String email    = etUsuario.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        ocultarError();

        // Validaciones locales (se muestran en el mensaje de error del login)
        if (email.isEmpty()) {
            BaseActivity.marcarBordeError(etUsuario);
            mostrarError(getString(R.string.error_ingresar_tu_correo));
            etUsuario.requestFocus();
            return;
        }
        if (!LoginValidator.isValidEmail(email)) {
            BaseActivity.marcarBordeError(etUsuario);
            mostrarError(getString(R.string.error_ingresar_correo_valido));
            etUsuario.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            BaseActivity.marcarBordeError(contenedorPassword);
            mostrarError(getString(R.string.error_ingresar_tu_contrasena));
            etPassword.requestFocus();
            return;
        }

        viewModel.login(email, password);
    }

    private void mostrarError(String mensaje) {
        tvErrorLogin.setText(mensaje);
        tvErrorLogin.setVisibility(TextView.VISIBLE);
        BaseActivity.desplazarAlMensaje(tvErrorLogin);
    }

    private void ocultarError() {
        tvErrorLogin.setVisibility(TextView.GONE);
        BaseActivity.limpiarBordesError(etUsuario, contenedorPassword);
    }

    private void restaurarBoton() {
        btnLogin.setEnabled(true);
        btnLogin.setText(R.string.login_ingresar);
    }
}