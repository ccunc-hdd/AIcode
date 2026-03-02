const http = require('http');

const options = {
  hostname: 'localhost',
  port: 80,
  path: '/system/notice',
  method: 'GET'
};

const req = http.request(options, (res) => {
  console.log(`STATUS: ${res.statusCode}`);
  res.on('data', (chunk) => {
    // console.log(`BODY: ${chunk}`);
  });
});
req.on('error', (e) => {
  console.error(`problem with request: ${e.message}`);
});
req.end();
