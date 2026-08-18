const WebSocket = require('ws');
const http = require('http');
const https = require('https');

const PORT = 8788;
const TOKEN = 'dd51f2f002dd0000ab2ccf182d11b8f8051691bda71bfdfef1c534fb99e0ed93';
const GROQ_API_KEY = 'YOUR_GROQ_API_KEY';
const OPENAI_API_KEY = 'YOUR_OPENAI_API_KEY';
const GEMINI_API_KEY = 'AIzaSyDR5yfaG7OG8sMTUj8kfQEb8T9pN8BM6Lk';
const OPENROUTER_API_KEY = 'YOUR_OPENROUTER_API_KEY';

const server = http.createServer((req, res) => {
  if (req.url === '/health') {
    res.writeHead(200, { 'Content-Type': 'application/json' });
    res.end(JSON.stringify({ status: 'ok', phones: wsConnections.size }));
  } else {
    res.writeHead(404);
    res.end('Not found');
  }
});

const wss = new WebSocket.Server({ server, path: '/phone' });

const wsConnections = new Map();
const conversations = new Map();

wss.on('connection', (ws, req) => {
  console.log('📱 Phone connected!');
  
  ws.on('message', async (data) => {
    try {
      const msg = JSON.parse(data.toString());
      console.log('MSG:', msg.type);

      // Registration - THIS IS THE KEY
      if (msg.type === 'register') {
        console.log('Register:', msg.deviceId, msg.token?.substring(0,10)+'...');
        
        // Validate token
        if (msg.token !== TOKEN) {
          ws.send(JSON.stringify({ 
            type: 'agent_status', 
            text: 'Invalid token. Check PHONE_AGENT_TOKEN on the PC bridge.'
          }));
          ws.close(4001, 'invalid token');
          return;
        }

        const deviceId = msg.deviceId;
        wsConnections.set(deviceId, ws);
        conversations.set(deviceId, []);
        console.log('✅ Registered:', deviceId);

        // MUST send agent_status with "Registered <deviceId>" - exact match!
        ws.send(JSON.stringify({
          type: 'agent_status',
          text: `Registered ${deviceId}`
        }));

        // Send available models
        ws.send(JSON.stringify({
          type: 'chat.models',
          models: [
            { id: 'groq-llama', name: 'Llama 3.3 70B', provider: 'groq', available: true },
            { id: 'openai-gpt4o', name: 'GPT-4o', provider: 'openai', available: true },
            { id: 'gemini-1.5', name: 'Gemini 1.5', provider: 'gemini', available: true }
          ]
        }));

        // Auto-open a chat session
        setTimeout(() => {
          ws.send(JSON.stringify({
            type: 'chat.state',
            sessionKey: 'default-session',
            model: 'groq-llama'
          }));
        }, 100);
      }

      // Handle chat messages
      if (msg.type === 'chat.send') {
        const text = msg.text || '';
        const deviceId = getDeviceId(ws);
        const history = conversations.get(deviceId) || [];
        
        console.log('💬:', text.substring(0, 50));
        
        try {
          const response = await groqChat(text, history);
          history.push({role:'user',content:text});
          history.push({role:'assistant',content:response});
          if (history.length > 20) conversations.set(deviceId, history.slice(-20));
          
          ws.send(JSON.stringify({ type: 'chat.delta', text: response }));
          ws.send(JSON.stringify({ type: 'chat.final', text: response }));
        } catch(e) {
          ws.send(JSON.stringify({ type: 'chat.final', text: 'Maafi puchna - error hai. Please try again.' }));
        }
      }

      if (msg.type === 'user_request') {
        const text = msg.text || '';
        const deviceId = msg.deviceId || getDeviceId(ws);
        const history = conversations.get(deviceId) || [];
        
        try {
          const response = await groqChat(text, history);
          history.push({role:'user',content:text});
          history.push({role:'assistant',content:response});
          
          ws.send(JSON.stringify({ type: 'chat.delta', text: response }));
          ws.send(JSON.stringify({ type: 'chat.final', text: response }));
        } catch(e) {
          ws.send(JSON.stringify({ type: 'chat.final', text: 'Maafi puchna - thoda technical issue.' }));
        }
      }

      if (msg.type === 'chat.open') {
        ws.send(JSON.stringify({
          type: 'chat.state',
          sessionKey: 'default-session',
          model: 'groq-llama'
        }));
      }

    } catch(e) {
      console.log('Parse error:', e.message);
    }
  });

  ws.on('close', () => {
    for (const [id, socket] of wsConnections) {
      if (socket === ws) {
        wsConnections.delete(id);
        conversations.delete(id);
        console.log('❌ Disconnected:', id);
        break;
      }
    }
  });
});

function getDeviceId(ws) {
  for (const [id, socket] of wsConnections) {
    if (socket === ws) return id;
  }
  return 'unknown';
}

async function groqChat(message, history) {
  return new Promise((resolve, reject) => {
    const msgs = [
      { role: 'system', content: 'You are a helpful AI assistant. Reply in Hinglish, keep it short and friendly.' },
      ...history,
      { role: 'user', content: message }
    ];

    const data = JSON.stringify({
      model: 'openai/gpt-oss-20b',
      messages: msgs,
      max_tokens: 500,
      temperature: 0.7
    });

    const req = https.request('https://api.groq.com/openai/v1/chat/completions', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'Authorization': `Bearer ${GROQ_API_KEY}` }
    }, (res) => {
      let body = '';
      res.on('data', c => body += c);
      res.on('end', () => {
        try {
          const r = JSON.parse(body);
          if (r.choices?.[0]?.message?.content) resolve(r.choices[0].message.content);
          else reject(new Error(r.error?.message || 'No response'));
        } catch(e) { reject(e); }
      });
    });
    req.on('error', reject);
    req.write(data);
    req.end();
  });
}

server.listen(PORT, '0.0.0.0', () => {
  console.log('AI Bridge running on port ' + PORT);
});

