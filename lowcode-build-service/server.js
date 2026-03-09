const express = require('express');
const cors = require('cors');
const { buildPage } = require('./build.js');

const app = express();
app.use(cors());
app.use(express.json());

app.post('/build', async (req, res) => {
    const { pageCode, version, vueSource } = req.body;

    if (!pageCode || !version || !vueSource) {
        return res.status(400).json({ error: "Missing required fields" });
    }

    try {
        console.log(`[BUILD] Starting build for ${pageCode} - ${version}`);
        const resultDist = await buildPage(pageCode, version, vueSource);
        res.json({ success: true, distFile: resultDist, message: "Build completed successfully" });
    } catch (err) {
        console.error(`[BUILD ERROR]`, err);
        res.status(500).json({ error: err.message });
    }
});

const PORT = 3000;
app.listen(PORT, () => {
    console.log(`Build service listening on port ${PORT}`);
});
