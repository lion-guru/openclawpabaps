const WebSocket = require('ws');
const http = require('http');
const https = require('https');

const PORT = 8788;
const TOKEN = 'dd51f2f002dd0000ab2ccf182d11b8f8051691bda71bfdfef1c534fb99e0ed93';

const server = http.createServer((req, res) => {
  res.writeHead(200, { 'Content-Type': 'application/json' });
  res.end(JSON.stringify({ status: 'ok' }));
});

const wss = new WebSocket.Server({ server, path: '/phone' });

wss.on('connection', (ws, req) => {
  console.log('PHONE CONNECTED');
  
  ws.on('message', async (data) => {
    try {
      const msg = JSON.parse(data.toString());
      console.log('MESSAGE:', JSON.stringify(msg, null, 2));
      
      // Try to handle all possible message types
      if (msg.type === 'register' || msg.type === 'connect') {
        console.log('TOKEN MATCH:', msg.token === TOKEN);
        ws.send(JSON.stringify({ type: 'agent_status', text: 'Registered test-device' }));
      }
      
      // Echo back any message type we see with a generic response
      if (msg.type && msg.type.startsWith('chat')) {
        ws.send(JSON.stringify({ type: 'chat.delta', text: 'Hello from AI! How can I help you?' }));
        ws.send(JSON.stringify({ type: 'chat.final', text: 'Hello from AI! How can I help you?' }));
      }
    } catch (e) {
      console.log('RAW MESSAGE:', data.toString().substring(0, 500));
    }
  });
  
  ws.on('close', () => console.log('PHONE DISCONNECTED'));
  ws.on('error', (e) => console.log('ERROR:', e.message));
});

server.listen(PORT, '0.0.0.0', () => {
  console.log('DEBUG BRIDGE on port ' + PORT);
});
