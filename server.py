
import http.server
import socketserver
import os
import subprocess

PORT = 8000

class MyHttpRequestHandler(http.server.SimpleHTTPRequestHandler):
    def do_POST(self):
        if self.path == '/convert':
            content_length = int(self.headers['Content-Length'])
            post_data = self.rfile.read(content_length)
            markdown_text = post_data.decode('utf-8')

            # Write markdown to a temp file
            with open("temp.md", "w") as f:
                f.write(markdown_text)

            # Run the java converter
            subprocess.run(["javac", "Leer_Linea_x_Linea.java"])
            subprocess.run(["java", "Leer_Linea_x_Linea", "temp.md", "temp.html"])

            # Read the generated html
            with open("temp.html", "r") as f:
                html_output = f.read()
            
            # Clean up temp files
            os.remove("temp.md")
            os.remove("temp.html")

            # Send the html back to the client
            self.send_response(200)
            self.send_header("Content-type", "text/html")
            self.end_headers()
            self.wfile.write(html_output.encode('utf-8'))
        else:
            # For other POST requests, fall back to the default handler
            super().do_POST()

Handler = MyHttpRequestHandler

with socketserver.TCPServer(("", PORT), Handler) as httpd:
    print("serving at port", PORT)
    httpd.serve_forever()

