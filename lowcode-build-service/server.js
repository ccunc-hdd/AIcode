const express = require('express');
const cors = require('cors');
const path = require('path');
const { buildPage } = require('./build.js');

const app = express();
app.use(cors());
app.use(express.json());

const fs = require('fs');
const logFile = path.resolve(__dirname, 'build_service.log');

function logToFile(msg) {
    const time = new Date().toLocaleString();
    fs.appendFileSync(logFile, `[${time}] ${msg}\n`);
    console.log(msg);
}

app.post('/build', async (req, res) => {
    const { pageCode, version, vueSource, category } = req.body;

    if (!pageCode || !version || !vueSource) {
        logToFile(`[ERROR] Missing required fields in request`);
        return res.status(400).json({ error: "Missing required fields" });
    }

    try {
        logToFile(`[BUILD] Starting build for ${pageCode} - ${version} (category: ${category || 'default'})`);
        const resultDist = await buildPage(pageCode, version, vueSource, category, logToFile);
        res.json({ success: true, distFile: resultDist, message: "Build completed successfully" });
    } catch (err) {
        logToFile(`[BUILD ERROR] ${err.stack || err.message}`);
        res.status(500).json({ error: err.message });
    }
});

const PORT = 3000;
app.listen(PORT, () => {
    console.log(`Build service listening on port ${PORT}`);
});
