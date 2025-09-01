import java.io.BufferedReader;   
import java.io.FileReader;
import java.io.IOException;


public class Leer_Linea_x_Linea {
    public static void main(String[] args) {
        String rutaArchivo = "ejemplo_2.md"; // Cambia esto por la ruta de tu archivo

        try (BufferedReader br = new BufferedReader(new FileReader(rutaArchivo))) {
            String linea;
            while ((linea = br.readLine()) != null) {
                System.out.println(linea);
            }
        } catch (IOException e) {
            System.err.println("No se encontro ni bosta  " + e.getMessage());
        }
    }
}   