const { WebSocketServer } = require('ws');
const http = require('http');

const PORT = 8788;
const TOKEN = 'dd51f2f002dd0000ab2ccf182d11b8f8051691bda71bfdfef1c534fb99e0ed93';

// HTTP server for health check
const server = http.createServer((req, res) => {
  if (req.url === '/health') {
    res.writeHead(200, { 'Content-Type': 'application/json' });
    res.end(JSON.stringify({ status: 'ok', phones: phones.length }));
  } else {
    res.writeHead(404);
    res.end('Not found');
  }
});

// WebSocket server
const wss = new WebSocketServer({ server, path: '/phone' });

const phones = new Map();

wss.on('connection', (ws, req) => {
  console.log('📱 Phone connected!');
  
  ws.on('message', async (data) => {
    try {
      const msg = JSON.parse(data.toString());
      console.log('📨 Received:', msg.type);
      
      if (msg.type === 'register') {
        // Validate token
        if (msg.token !== TOKEN) {
          ws.send(JSON.stringify({ type: 'error', message: 'Invalid token' }));
          ws.close();
          return;
        }
        
        const deviceId = msg.deviceId || 'unknown';
        phones.set(deviceId, ws);
        console.log(`✅ Phone registered: ${deviceId}`);
        
        // Send registration success
        ws.send(JSON.stringify({ 
          type: 'agent_status', 
          text: `Registered ${deviceId}` 
        }));
        
        // Send available models
        ws.send(JSON.stringify({
          type: 'chat.models',
          models: [
            { id: 'groq-llama', name: 'Llama 3.3 (Groq)', provider: 'groq' },
            { id: 'openai-gpt', name: 'GPT-4o (OpenAI)', provider: 'openai' }
          ]
        }));
      }
      
      if (msg.type === 'chat.send') {
        const text = msg.text || '';
        console.log(`💬 Chat from phone: ${text}`);
        
        // Simple echo for now - replace with actual AI
        const response = `Aapne kaha: "${text}". Main abhi setup ho raha hoon!`;
        
        ws.send(JSON.stringify({
          type: 'chat.delta',
          text: response
        }));
        
        ws.send(JSON.stringify({
          type: 'chat.final',
          text: response
        }));
      }
      
    } catch (error) {
      console.error('Error:', error.message);
    }
  });
  
  ws.on('close', () => {
    // Remove from phones map
    for (const [id, socket] of phones) {
      if (socket === ws) {
        phones.delete(id);
        console.log(`❌ Phone disconnected: ${id}`);
        break;
      }
    }
  });
});

server.listen(PORT, '0.0.0.0', () => {
  console.log(`
╔══════════════════════════════════════════════╗
║  🤖 Lynk Bridge Server Running!             ║
║  Port: ${PORT}                                ║
║  Token: ${TOKEN.substring(0, 8)}...           ║
║                                              ║
║  Phone se connect karne ke liye:             ║
║  URL: ws://192.168.29.121:${PORT}/phone      ║
╚══════════════════════════════════════════════╝
  `);
});
