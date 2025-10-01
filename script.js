function convert() {
    const markdownInput = document.getElementById('markdown-input').value;

    fetch('/convert', {
        method: 'POST',
        headers: {
            'Content-Type': 'text/plain',
        },
        body: markdownInput,
    })
    .then(response => response.text())
    .then(html => {
        document.getElementById('html-output').innerHTML = html;
    })
    .catch(error => {
        console.error('Error:', error);
        alert('An error occurred during the conversion.');
    });
}