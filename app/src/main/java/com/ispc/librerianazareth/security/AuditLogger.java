package com.ispc.librerianazareth.security;

import android.content.Context;
import android.util.Log;

import com.ispc.librerianazareth.data.local.TokenManager;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Registro de auditoría de eventos de seguridad (AUT-SEC-LOG).
 *
 * Cada evento se escribe como una línea JSON con los campos mínimos requeridos:
 * fecha/hora (UTC), usuario, rol, acción, recurso, resultado y detalle.
 *
 * Los registros se envían al Logcat (tag "AUDIT") y se persisten en un archivo
 * rotativo dentro del almacenamiento privado de la app:
 * files/auditoria/audit.log (+ audit.log.1, audit.log.2).
 *
 * Es defensivo: si algo falla al recolectar la sesión o escribir el archivo,
 * el evento igual se emite por Logcat y nunca interrumpe el flujo de la app.
 */
public final class AuditLogger {

    private static final String TAG = "AUDIT";

    /** Acciones auditables. */
    public static final class Action {
        public static final String LOGIN_EXITO = "LOGIN_EXITO";
        public static final String LOGIN_FALLO = "LOGIN_FALLO";
        public static final String LOGOUT = "LOGOUT";
        public static final String SESION_INVALIDADA = "SESION_INVALIDADA";
        public static final String ACCESO_DENEGADO = "ACCESO_DENEGADO";
        public static final String PASSWORD_CAMBIO = "PASSWORD_CAMBIO";
        public static final String ROL_CAMBIO = "ROL_CAMBIO";
        public static final String USUARIO_CREADO = "USUARIO_CREADO";
        public static final String USUARIO_MODIFICADO = "USUARIO_MODIFICADO";
        public static final String USUARIO_ELIMINADO = "USUARIO_ELIMINADO";
        public static final String PRODUCTO_CREADO = "PRODUCTO_CREADO";
        public static final String PRODUCTO_MODIFICADO = "PRODUCTO_MODIFICADO";
        public static final String PRODUCTO_ELIMINADO = "PRODUCTO_ELIMINADO";
        public static final String VENTA_REGISTRADA = "VENTA_REGISTRADA";
        public static final String VENTA_CANCELADA = "VENTA_CANCELADA";
        public static final String ERROR_SERVIDOR = "ERROR_SERVIDOR";

        private Action() {
        }
    }

    /** Resultado de la operación. */
    public static final class Result {
        public static final String EXITO = "EXITO";
        public static final String DENEGADO = "DENEGADO";
        public static final String ERROR = "ERROR";

        private Result() {
        }
    }

    private static final String DIRECTORIO = "auditoria";
    private static final String ARCHIVO = "audit.log";
    private static final long MAX_BYTES = 512 * 1024;
    private static final int MAX_ROTADOS = 2;
    private static final int MAX_DETALLE = 500;

    private static volatile AuditLogger instancia;

    private final Context appContext;
    private final File dir;
    private final File archivo;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private volatile TokenManager tokenManager;

    private AuditLogger(Context context) {
        this.appContext = context.getApplicationContext();
        this.dir = new File(appContext.getFilesDir(), DIRECTORIO);
        this.archivo = new File(dir, ARCHIVO);
    }

    /** Debe llamarse una vez al arrancar la app. */
    public static void init(Context context) {
        if (instancia == null) {
            synchronized (AuditLogger.class) {
                if (instancia == null) {
                    instancia = new AuditLogger(context);
                }
            }
        }
    }

    /** Archivo de auditoría activo (para diagnóstico/exportación). */
    public static File archivoDeLogs(Context context) {
        return new File(new File(context.getApplicationContext().getFilesDir(), DIRECTORIO), ARCHIVO);
    }

    /**
     * Registra un evento de auditoría.
     *
     * @param accion    constante de {@link Action}.
     * @param recurso   recurso afectado (p. ej. "usuarios/12", "productos/5", "auth/login").
     * @param resultado constante de {@link Result}.
     * @param detalle   texto libre adicional (se recorta a 500 caracteres).
     */
    public static void log(String accion, String recurso, String resultado, String detalle) {
        AuditLogger logger = instancia;
        if (logger == null) {
            Log.w(TAG, "AuditLogger no inicializado; evento descartado: " + accion);
            return;
        }
        logger.escribir(accion, recurso, resultado, detalle);
    }

    private void escribir(String accion, String recurso, String resultado, String detalle) {
        final String linea = construirLinea(accion, recurso, resultado, detalle);
        Log.i(TAG, linea);
        io.execute(() -> escribirArchivo(linea));
    }

    private String construirLinea(String accion, String recurso, String resultado, String detalle) {
        String usuario = "";
        String rol = "";
        try {
            if (tokenManager == null) {
                synchronized (this) {
                    if (tokenManager == null) {
                        tokenManager = new TokenManager(appContext);
                    }
                }
            }
            usuario = tokenManager.getUsername();
            rol = tokenManager.getRole();
        } catch (Exception ignored) {
            // Sin sesión disponible (p. ej. en un login fallido): se deja vacío.
        }

        String ts = timestamp();
        try {
            JSONObject o = new JSONObject();
            o.put("ts", ts);
            o.put("usuario", usuario);
            o.put("rol", rol);
            o.put("accion", accion);
            o.put("recurso", recurso != null ? recurso : "");
            o.put("resultado", resultado != null ? resultado : "");
            o.put("detalle", recortar(detalle));
            return o.toString();
        } catch (Exception e) {
            return "ts=" + ts + " usuario=" + usuario + " rol=" + rol
                    + " accion=" + accion + " recurso=" + recurso
                    + " resultado=" + resultado + " detalle=" + recortar(detalle);
        }
    }

    private static String recortar(String detalle) {
        if (detalle == null) {
            return "";
        }
        String limpio = detalle.replace("\n", " ").replace("\r", " ");
        return limpio.length() > MAX_DETALLE ? limpio.substring(0, MAX_DETALLE) : limpio;
    }

    private static String timestamp() {
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", Locale.US);
        fmt.setTimeZone(TimeZone.getTimeZone("UTC"));
        return fmt.format(new Date());
    }

    private void escribirArchivo(String linea) {
        try {
            if (!dir.exists()) {
                //noinspection ResultOfMethodCallIgnored
                dir.mkdirs();
            }
            rotarSiHaceFalta();
            try (FileOutputStream fos = new FileOutputStream(archivo, true)) {
                fos.write((linea + "\n").getBytes("UTF-8"));
            }
        } catch (IOException e) {
            Log.e(TAG, "No se pudo escribir el log de auditoría", e);
        }
    }

    private void rotarSiHaceFalta() {
        if (!archivo.exists() || archivo.length() < MAX_BYTES) {
            return;
        }
        // audit.log -> audit.log.1 -> audit.log.2 (se conservan MAX_ROTADOS)
        for (int i = MAX_ROTADOS; i >= 1; i--) {
            File origen = (i == 1) ? archivo : new File(dir, ARCHIVO + "." + (i - 1));
            File destino = new File(dir, ARCHIVO + "." + i);
            if (origen.exists()) {
                if (destino.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    destino.delete();
                }
                //noinspection ResultOfMethodCallIgnored
                origen.renameTo(destino);
            }
        }
    }
}
