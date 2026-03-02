const http = require('http');

const data = JSON.stringify({
  username: "admin",
  password: "admin123"
});

const loginOpt = {
  hostname: 'localhost',
  port: 8080,
  path: '/login',
  method: 'POST',
  headers: { 'Content-Type': 'application/json', 'Content-Length': Buffer.byteLength(data) }
};

const req = http.request(loginOpt, (res) => {
  let body = '';
  res.on('data', chunk => body += chunk);
  res.on('end', () => {
    let result = JSON.parse(body);
    if (!result.token) {
        console.log("Mocking captcha to bypass login...");
        // Since captcha failed, we directly query the DB to see if the menu is disabled somehow?
        return;
    }
  });
});
req.write(data);
req.end();
