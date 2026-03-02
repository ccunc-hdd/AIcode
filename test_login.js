const http = require('http');

const data = JSON.stringify({
  username: "admin",
  password: "admin123"
});

const options = {
  hostname: 'localhost',
  port: 8080,
  path: '/login',
  method: 'POST',
  headers: {
    'Content-Type': 'application/json',
    'Content-Length': Buffer.byteLength(data)
  }
};

const req = http.request(options, (res) => {
  let body = '';
  res.on('data', (chunk) => body += chunk);
  res.on('end', () => {
    try {
      const result = JSON.parse(body);
      if (result.token) {
        console.log("Token: " + result.token);
        getRouters(result.token);
      } else {
        console.log("Login failed: " + body);
      }
    } catch(e) { console.error(e); }
  });
});
req.write(data);
req.end();

function getRouters(token) {
  const req2 = http.request({
    hostname: 'localhost',
    port: 8080,
    path: '/getRouters',
    method: 'GET',
    headers: { 'Authorization': 'Bearer ' + token }
  }, (res) => {
    let body = '';
    res.on('data', (chunk) => body += chunk);
    res.on('end', () => console.log("Routers: " + body.substring(0, 500) + "..."));
  });
  req2.end();
}
