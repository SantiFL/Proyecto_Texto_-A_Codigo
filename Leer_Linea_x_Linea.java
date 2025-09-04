import java.io.BufferedReader;    // Importa la clase BufferedReader para leer el archivo y lo guarda en la ram
import java.io.FileReader;      // Importa la clase FileReader para leer el archivo desde el sistema de archivos
import java.io.IOException;         // Importa la clase IOException para manejar errores de entrada/salida


public class Leer_Linea_x_Linea {
    public static void main(String[] args) {
        String rutaArchivo = "ejemplo_4.txt"; // Cambia esto por la ruta de tu archivo

        try (BufferedReader br = new BufferedReader(new FileReader(rutaArchivo))) { // Crea un BufferedReader para leer el archivo
            String linea;       //crea una variable para guardar cada linea
            while ((linea = br.readLine()) != null) {  // Lee el archivo linea por linea hasta que no haya mas lineas
                System.out.println(linea);      // Imprime la linea leida
                if(linea.startsWith("# ")) {        // Verifica si la linea empieza con "# "
                    System.out.println("Contiene un h1"); // Si es asi, imprime "Contiene un h1"
                } else if (linea.startsWith("## ")) { // Verifica si la linea empieza con "## "
                    System.out.println("contiene un h2"); // Si es asi, imprime "Contiene un h2"    
                } else {                                                
                    System.out.println("No se encontraron nada"); // Si no es ninguna de las dos, imprime "No se encontraron nada"
                }

            }
        } catch (IOException e) { // Maneja cualquier error de entrada/salida
            System.err.println("No se encontro ni bosta  " + e.getMessage()); // Imprime un mensaje de error si no se encuentra el archivo
        }

    }
}   