const { WebSocketServer } = require('ws');
const http = require('http');
const https = require('https');

const PORT = 8788;
const TOKEN = 'dd51f2f002dd0000ab2ccf182d11b8f8051691bda71bfdfef1c534fb99e0ed93';
const GROQ_API_KEY = 'YOUR_GROQ_API_KEY';
const OPENAI_API_KEY = 'YOUR_OPENAI_API_KEY';

// HTTP server for health check
const server = http.createServer((req, res) => {
  if (req.url === '/health') {
    res.writeHead(200, { 'Content-Type': 'application/json' });
    res.end(JSON.stringify({ status: 'ok', phones: phones.size }));
  } else {
    res.writeHead(404);
    res.end('Not found');
  }
});

// WebSocket server
const wss = new WebSocketServer({ server, path: '/phone' });

const phones = new Map();
const conversations = new Map();

wss.on('connection', (ws, req) => {
  console.log('📱 Phone connected!');
  
  ws.on('message', async (data) => {
    try {
      const msg = JSON.parse(data.toString());
      console.log('📨 Received:', msg.type);
      
      if (msg.type === 'register') {
        if (msg.token !== TOKEN) {
          ws.send(JSON.stringify({ type: 'error', message: 'Invalid token' }));
          ws.close();
          return;
        }
        
        const deviceId = msg.deviceId || 'unknown';
        phones.set(deviceId, ws);
        conversations.set(deviceId, []);
        console.log(`✅ Phone registered: ${deviceId}`);
        
        ws.send(JSON.stringify({ 
          type: 'agent_status', 
          text: `Registered ${deviceId}` 
        }));
        
        ws.send(JSON.stringify({
          type: 'chat.models',
          models: [
            { id: 'groq-llama', name: 'Llama 3.3 70B (Groq)', provider: 'groq' },
            { id: 'openai-gpt', name: 'GPT-4o (OpenAI)', provider: 'openai' }
          ]
        }));
      }
      
      if (msg.type === 'chat.send') {
        const text = msg.text || '';
        const deviceId = getDeviceId(ws);
        const history = conversations.get(deviceId) || [];
        
        console.log(`💬 Chat: ${text}`);
        
        // Try Groq first (fast, cheap)
        try {
          const response = await groqChat(text, history);
          history.push({ role: 'user', content: text });
          history.push({ role: 'assistant', content: response });
          if (history.length > 20) conversations.set(deviceId, history.slice(-20));
          
          // Stream response
          for (const chunk of response) {
            ws.send(JSON.stringify({
              type: 'chat.delta',
              text: chunk
            }));
          }
          
          ws.send(JSON.stringify({
            type: 'chat.final',
            text: response
          }));
        } catch (error) {
          console.error('AI Error:', error.message);
          ws.send(JSON.stringify({
            type: 'chat.final',
            text: 'Maafi puchna - thoda technical issue hai. Kripya dubara koshish karein.'
          }));
        }
      }
      
    } catch (error) {
      console.error('Error:', error.message);
    }
  });
  
  ws.on('close', () => {
    for (const [id, socket] of phones) {
      if (socket === ws) {
        phones.delete(id);
        conversations.delete(id);
        console.log(`❌ Disconnected: ${id}`);
        break;
      }
    }
  });
});

function getDeviceId(ws) {
  for (const [id, socket] of phones) {
    if (socket === ws) return id;
  }
  return 'unknown';
}

async function groqChat(message, history) {
  return new Promise((resolve, reject) => {
    const messages = [
      { role: 'system', content: 'You are a helpful AI assistant. Answers should be short, friendly, and in Hinglish. Keep responses conversational.' },
      ...history,
      { role: 'user', content: message }
    ];
    
    const data = JSON.stringify({
      model: 'llama-3.3-70b-versatile',
      messages: messages,
      max_tokens: 500,
      temperature: 0.7
    });
    
    const req = https.request('https://api.groq.com/openai/v1/chat/completions', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${GROQ_API_KEY}`
      }
    }, (res) => {
      let body = '';
      res.on('data', chunk => body += chunk);
      res.on('end', () => {
        try {
          const result = JSON.parse(body);
          if (result.choices && result.choices[0]) {
            resolve(result.choices[0].message.content);
          } else {
            reject(new Error('No response from Groq'));
          }
        } catch (e) {
          reject(e);
        }
      });
    });
    
    req.on('error', reject);
    req.write(data);
    req.end();
  });
}

server.listen(PORT, '0.0.0.0', () => {
  console.log(`
╔══════════════════════════════════════════════╗
║  🤖 AI Phone Agent Bridge Running!         ║
║  Port: ${PORT}                                ║
║  Token: ${TOKEN.substring(0, 8)}...           ║
║  AI: Groq Llama 3.3 70B                      ║
║                                              ║
║  Phone URL: ws://192.168.29.121:${PORT}/phone║
╚══════════════════════════════════════════════╝
  `);
});

