import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class Leer_Linea_x_Linea {
    public static void main(String[] args) {
        if (args.length < 2) {
            System.err.println("Usage: java Leer_Linea_x_Linea <input.md> <output.html>");
            return;
        }
        String rutaArchivo = args[0];  // entrada
        String salida      = args[1];  // salida

        StringBuilder body = new StringBuilder();

        boolean enListaUL = false;
        boolean enListaOL = false;
        boolean enBloqueCodigo = false;      // para ``` o sangría
        boolean enBloqueCodigoPorFences = false;
        int nivelCita = 0; // 0 = fuera de blockquote

        try (BufferedReader br = new BufferedReader(new FileReader(rutaArchivo))) {
            String linea;
            while ((linea = br.readLine()) != null) {
                String t = linea.trim();

                // -------------------------
                // 0) Bloques de código con fences ```
                // -------------------------
                if (t.startsWith("```")) {
                    if (!enBloqueCodigo) {
                        cerrarListasYCitas(body);
                        enListaUL = enListaOL = false;
                        while (nivelCita > 0) { body.append("</blockquote>\n"); nivelCita--; }
                        body.append("<pre><code>\n");
                        enBloqueCodigo = true;
                        enBloqueCodigoPorFences = true;
                    } else if (enBloqueCodigoPorFences) {
                        body.append("</code></pre>\n");
                        enBloqueCodigo = false;
                        enBloqueCodigoPorFences = false;
                    }
                    continue;
                }

                // -------------------------
                // 0-bis) Bloque de código por sangría (4 espacios o tab)
                // (solo si NO estamos en fences)
                // -------------------------
                boolean esSangrada = !enBloqueCodigoPorFences &&
                        (linea.startsWith("    ") || linea.startsWith("\t"));
                if (esSangrada && !enBloqueCodigo) {
                    cerrarListasYCitas(body);
                    enListaUL = enListaOL = false;
                    while (nivelCita > 0) { body.append("</blockquote>\n"); nivelCita--; }
                    body.append("<pre><code>\n");
                    enBloqueCodigo = true;
                }
                if (enBloqueCodigo && (enBloqueCodigoPorFences || esSangrada)) {
                    String contenido = linea;
                    if (!enBloqueCodigoPorFences) {
                        // quitar una sangría visual
                        contenido = linea.startsWith("\t") ? linea.substring(1)
                                : linea.length() >= 4 ? linea.substring(4) : "";
                    }
                    body.append(escaparHtml(contenido)).append("\n");
                    continue;
                }
                if (enBloqueCodigo && !esSangrada && !enBloqueCodigoPorFences) {
                    body.append("</code></pre>\n");
                    enBloqueCodigo = false;
                    // seguimos con la línea actual como normal
                }

                // -------------------------
                // 1) Regla horizontal
                // -------------------------
                if (t.equals("***") || t.equals("---") || t.equals("___")) {
                    cerrarListasYCitas(body);
                    enListaUL = enListaOL = false;
                    while (nivelCita > 0) { body.append("</blockquote>\n"); nivelCita--; }
                    body.append("<hr/>\n");
                    continue;
                }

                // -------------------------
                // 2) Citas con '>' anidadas
                // -------------------------
                int nCitas = contarMayoresIniciales(t);
                if (nCitas > 0) {
                    while (nivelCita < nCitas) { body.append("<blockquote>\n"); nivelCita++; }
                    while (nivelCita > nCitas) { body.append("</blockquote>\n"); nivelCita--; }
                    String resto = t.substring(nCitas).trim();
                    if (!resto.isEmpty()) body.append("<p>").append(procesarInline(resto)).append("</p>\n");
                    else body.append("<p></p>\n");
                    continue;
                } else {
                    while (nivelCita > 0) { body.append("</blockquote>\n"); nivelCita--; }
                }

                // -------------------------
                // 3) Lista UL: "* "
                // -------------------------
                if (t.startsWith("* ")) {
                    if (enListaOL) { body.append("</ol>\n"); enListaOL = false; }
                    if (!enListaUL) { body.append("<ul>\n"); enListaUL = true; }
                    body.append("<li>").append(procesarInline(t.substring(2))).append("</li>\n");
                    continue;
                } else {
                    if (enListaUL) { body.append("</ul>\n"); enListaUL = false; }
                }

                // -------------------------
                // 4) Lista OL: "1. Item"
                // -------------------------
                if (esItemOL(t)) {
                    if (enListaUL) { body.append("</ul>\n"); enListaUL = false; }
                    if (!enListaOL) { body.append("<ol>\n"); enListaOL = true; }
                    body.append("<li>").append(procesarInline(quitarPrefijoOL(t))).append("</li>\n");
                    continue;
                } else {
                    if (enListaOL) { body.append("</ol>\n"); enListaOL = false; }
                }

                // -------------------------
                // 5) Títulos H1–H6
                // -------------------------
                int h = nivelTitulo(t);
                if (h >= 1) {
                    String texto = t.substring(h + 1); // saltea '#' *h + espacio
                    body.append("<h").append(h).append(">")
                        .append(procesarInline(texto))
                        .append("</h").append(h).append(">\n");
                    continue;
                }

                // -------------------------
                // 6) Línea vacía
                // -------------------------
                if (t.isEmpty()) {
                    // separador de párrafos
                    continue;
                }

                // -------------------------
                // 7) Párrafo normal
                // -------------------------
                body.append("<p>").append(procesarInline(linea)).append("</p>\n");
            }
        } catch (IOException e) {
            System.err.println("Error leyendo: " + e.getMessage());
            return;
        }

        // Cierres pendientes
        if (enBloqueCodigo) body.append("</code></pre>\n");
        if (enListaUL)      body.append("</ul>\n");
        if (enListaOL)      body.append("</ol>\n");
        while (nivelCita > 0) { body.append("</blockquote>\n"); nivelCita--; }

        // HTML envoltorio
        String html = """
                <!doctype html>
                <html>
                <head>
                  <meta charset="utf-8">
                  <title>MD → HTML</title>
                  <style>
                    body{font-family:system-ui,Segoe UI,Roboto,Helvetica,Arial,sans-serif;line-height:1.5;padding:24px;max-width:800px;margin:auto}
                    pre{background:#f6f8fa;padding:12px;border-radius:8px;overflow:auto}
                    code{font-family:ui-monospace,SFMono-Regular,Menlo,Consolas,monospace}
                    blockquote{border-left:4px solid #ddd;padding-left:12px;color:#555;margin:8px 0}
                    hr{border:0;border-top:1px solid #ddd;margin:16px 0}
                  </style>
                </head>
                <body>
                """ + body + """
                </body>
                </html>
                """;

        try (BufferedWriter bw = new BufferedWriter(new FileWriter(salida))) {
            bw.write(html);
            System.out.println("Generado: " + salida);
        } catch (IOException e) {
            System.err.println("Error al escribir: " + e.getMessage());
        }
    }

    // ===== Helpers de bloque =====

    private static void cerrarListasYCitas(StringBuilder body) {
        // esta función existe por si querés extender y llevar estado acá
        // (en esta versión el estado lo manejamos en main)
    }

    private static int nivelTitulo(String s) {
        int i = 0;
        while (i < s.length() && s.charAt(i) == '#') i++;
        if (i >= 1 && i <= 6 && i < s.length() && s.charAt(i) == ' ') return i;
        return 0;
    }

    private static int contarMayoresIniciales(String s) {
        int i = 0;
        while (i < s.length() && s.charAt(i) == '>') i++;
        return i;
    }

    private static boolean esItemOL(String s) {
        int i = 0;
        while (i < s.length() && Character.isDigit(s.charAt(i))) i++;
        return i > 0 && i + 1 < s.length() && s.charAt(i) == '.' && s.charAt(i + 1) == ' ';
    }
    private static String quitarPrefijoOL(String s) {
        int i = 0;
        while (i < s.length() && Character.isDigit(s.charAt(i))) i++;
        return s.substring(i + 2); // saltea ". "
    }

    // ===== Inline =====

    // Procesa: código en línea `...`, luego links/autolinks y por último énfasis (* y **).
    private static String procesarInline(String s) {
        StringBuilder out = new StringBuilder();
        StringBuilder buf = new StringBuilder();
        boolean enCode = false;
        int i = 0;

        while (i < s.length()) {
            char ch = s.charAt(i);
            if (ch == '`') {
                if (!enCode) {
                    // flush de buf como texto normal (links+énfasis)
                    out.append(procesarLinksYEnfasis(buf.toString()));
                    buf.setLength(0);
                    enCode = true;
                } else {
                    // cerramos el code con el contenido de buf escapado
                    out.append("<code>").append(escaparHtml(buf.toString())).append("</code>");
                    buf.setLength(0);
                    enCode = false;
                }
                i++;
            } else {
                buf.append(ch);
                i++;
            }
        }
        // flush final
        if (enCode) {
            // backtick sin cerrar → dejar literal con el backtick
            out.append(escaparHtml("`" + buf));
        } else {
            out.append(procesarLinksYEnfasis(buf.toString()));
        }
        return out.toString();
    }

    // Links [texto](url) y autolinks <http://...> o <email@...>
    private static String procesarLinksYEnfasis(String s) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < s.length()) {
            int a = s.indexOf('[', i);
            int angle = s.indexOf('<', i);

            // ¿autolink primero?
            if (angle != -1 && (a == -1 || angle < a)) {
                out.append(procesarEnfasisYEscape(s.substring(i, angle)));
                int close = s.indexOf('>', angle + 1);
                if (close == -1) {
                    out.append(escaparHtml(s.substring(angle)));
                    break;
                }
                String inside = s.substring(angle + 1, close).trim();
                String href = inside;
                if (inside.contains("@") && !inside.contains("://")) {
                    href = "mailto:" + inside;
                }
                out.append("<a href=\"").append(escaparAttr(href)).append("\">")
                   .append(escaparHtml(inside)).append("</a>");
                i = close + 1;
                continue;
            }

            // ¿link [texto](url)?
            if (a == -1) {
                out.append(procesarEnfasisYEscape(s.substring(i)));
                break;
            }
            int b = s.indexOf(']', a + 1);
            if (b == -1 || b + 1 >= s.length() || s.charAt(b + 1) != '(') {
                out.append(procesarEnfasisYEscape(s.substring(i, a + 1)));
                i = a + 1;
                continue;
            }
            int c = s.indexOf(')', b + 2);
            if (c == -1) {
                out.append(procesarEnfasisYEscape(s.substring(i, a + 1)));
                i = a + 1;
                continue;
            }
            String texto = s.substring(a + 1, b);
            String url   = s.substring(b + 2, c);
            out.append(procesarEnfasisYEscape(s.substring(i, a)));
            out.append("<a href=\"").append(escaparAttr(url)).append("\">")
               .append(procesarEnfasisYEscape(texto))
               .append("</a>");
            i = c + 1;
        }
        return out.toString();
    }

    // Énfasis: **negrita** (exactamente 2) y *itálica* (exactamente 1).
    // Otras cantidades de * quedan literales.
    private static String procesarEnfasisYEscape(String s) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        boolean strongAbierto = false;
        boolean emAbierto = false;
        int posStrongAbr = -1;
        int posEmAbr = -1;

        while (i < s.length()) {
            char ch = s.charAt(i);
            if (ch == '*') {
                int j = i;
                while (j < s.length() && s.charAt(j) == '*') j++;
                int run = j - i;

                if (run == 2) {
                    if (!strongAbierto) {
                        posStrongAbr = out.length();
                        out.append("<strong>");
                        strongAbierto = true;
                    } else {
                        out.append("</strong>");
                        strongAbierto = false;
                        posStrongAbr = -1;
                    }
                } else if (run == 1) {
                    if (!emAbierto) {
                        posEmAbr = out.length();
                        out.append("<em>");
                        emAbierto = true;
                    } else {
                        out.append("</em>");
                        emAbierto = false;
                        posEmAbr = -1;
                    }
                } else {
                    // 3, 4, ... -> literal
                    for (int k = 0; k < run; k++) out.append('*');
                }
                i = j;
            } else {
                // texto normal escapado
                if (ch == '&') out.append("&amp;");
                else if (ch == '<') out.append("&lt;");
                else if (ch == '>') out.append("&gt;");
                else out.append(ch);
                i++;
            }
        }

        // Revertir si quedó abierto sin cerrar
        if (strongAbierto && posStrongAbr != -1) {
            out.replace(posStrongAbr, posStrongAbr + "<strong>".length(), "**");
        }
        if (emAbierto && posEmAbr != -1) {
            out.replace(posEmAbr, posEmAbr + "<em>".length(), "*");
        }
        return out.toString();
    }

    // ===== utils de escape =====
    private static String escaparHtml(String s) {
        StringBuilder r = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c == '&') r.append("&amp;");
            else if (c == '<') r.append("&lt;");
            else if (c == '>') r.append("&gt;");
            else r.append(c);
        }
        return r.toString();
    }
    private static String escaparAttr(String s) {
        StringBuilder r = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c == '&') r.append("&amp;");
            else if (c == '<') r.append("&lt;");
            else if (c == '>') r.append("&gt;");
            else if (c == '"') r.append("&quot;");
            else r.append(c);
        }
        return r.toString();
    }
}
