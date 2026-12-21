const WebSocket = require('ws');
const express = require('express');
const http = require('http');

const app = express();
const server = http.createServer(app);

const wss = new WebSocket.Server({
    server,
    path: '/'
});

const clients = new Set();

function broadcast(payloadObj) {
    const message = JSON.stringify({
        ...payloadObj,
        timestamp: new Date().toISOString()
    });

    let sentCount = 0;
    clients.forEach((client) => {
        if (client.readyState === WebSocket.OPEN) {
            client.send(message);
            sentCount++;
        }
    });
    return sentCount;
}

wss.on('connection', (ws) => {
    clients.add(ws);
    console.log(`[WS] Client connected. Total: ${clients.size}`);

    ws.send(JSON.stringify({
        event: 'system_connected',
        data: { message: 'Connected to ALOSAURUS Realtime Server', activeClients: clients.size },
        timestamp: new Date().toISOString()
    }));

    ws.on('close', () => {
        clients.delete(ws);
        console.log(`[WS] Client disconnected. Total: ${clients.size}`);
    });

    ws.on('error', (err) => {
        console.error('[WS] Socket error:', err.message);
    });
});

app.use(express.json());

app.get('/health', (req, res) => {
    res.json({
        success: true,
        service: 'alosaurus-websocket-server',
        activeClients: clients.size
    });
});

app.post('/notify', (req, res) => {
    const { event, data } = req.body || {};
    if (!event) {
        return res.status(400).json({ success: false, message: 'Field event wajib diisi' });
    }
    const sentCount = broadcast({ event, data: data || {} });
    console.log(`[NOTIFY] Broadcasted "${event}" to ${sentCount} clients`);
    res.json({ success: true, sentTo: sentCount });
});

const PORT = process.env.PORT || 3000;
server.listen(PORT, () => {
    console.log(`ALOSAURUS WebSocket server running on ws://localhost:${PORT}`);
    console.log(`HTTP notify endpoint: http://localhost:${PORT}/notify`);
});
