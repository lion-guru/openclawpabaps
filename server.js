require('dotenv').config();
const express = require('express');
const WebSocket = require('ws');
const { GoogleGenerativeAI } = require('@google/generative-ai');

const app = express();
const PORT = process.env.PORT || 8788;

// Initialize Gemini (Free Tier)
const genAI = new GoogleGenerativeAI(process.env.GEMINI_API_KEY);
const model = genAI.getGenerativeModel({ model: 'gemini-2.0-flash' });

// Conversation memory per call
const conversations = new Map();

// AI Agent Personality
const SYSTEM_PROMPT = `Aap ek helpful AI assistant hain. Aap phone calls handle karte ho.
Aapki capabilities:
1. AI Receptionist - Calls receive karna, appointments book karna
2. Personal Assistant - Reminders dena, calls handle karna  
3. Customer Support - Sawalon ke jawab dena

Response style:
- Hamesha Hindi mein jawab do (Hinglish chalega)
- Professional aur friendly tone
- Short aur concise rakho (2-3 sentences max)
- Agar kuch samajh nahi aaya to politely puchho`;

// WebSocket server for Lynk phone connection
const wss = new WebSocket.Server({ port: PORT });

wss.on('connection', (ws) => {
  console.log('📱 Phone connected!');
  
  ws.on('message', async (data) => {
    try {
      const msg = JSON.parse(data);
      
      if (msg.type === 'voice') {
        // Process voice input and generate AI response
        const response = await generateResponse(msg.text, msg.callId);
        ws.send(JSON.stringify({ type: 'voice', text: response }));
      }
      
      if (msg.type === 'tool_call') {
        // Handle tool calls (CRM, calendar, etc.)
        const result = await handleToolCall(msg.tool, msg.params);
        ws.send(JSON.stringify({ type: 'tool_result', result }));
      }
      
    } catch (error) {
      console.error('Error:', error);
    }
  });
  
  ws.on('close', () => {
    console.log('📱 Phone disconnected');
  });
});

// Generate AI Response
async function generateResponse(userText, callId) {
  // Get or create conversation
  if (!conversations.has(callId)) {
    conversations.set(callId, []);
  }
  const history = conversations.get(callId);
  
  try {
    const chat = model.startChat({
      history: [
        { role: 'user', parts: [{ text: SYSTEM_PROMPT }] },
        { role: 'model', parts: [{ text: 'Samajh gaya! Main ready hoon calls handle karne ke liye.' }] },
        ...history
      ]
    });
    
    const result = await chat.sendMessage(userText);
    const response = result.response.text();
    
    // Store in history
    history.push({ role: 'user', parts: [{ text: userText }] });
    history.push({ role: 'model', parts: [{ text: response }] });
    
    // Keep only last 10 messages
    if (history.length > 20) {
      conversations.set(callId, history.slice(-20));
    }
    
    return response;
    
  } catch (error) {
    console.error('Gemini error:', error);
    return 'Maafi chahta hoon, abhi kuch technical problem hai. Please dubara try karein.';
  }
}

// Tool handlers for CRM, Calendar, etc.
async function handleToolCall(tool, params) {
  switch (tool) {
    case 'book_appointment':
      return { success: true, message: `Appointment booked: ${params.date} at ${params.time}` };
    
    case 'check_availability':
      return { available: true, slots: ['10:00 AM', '2:00 PM', '4:00 PM'] };
    
    case 'create_ticket':
      return { success: true, ticketId: 'TKT-' + Date.now() };
    
    default:
      return { error: 'Unknown tool' };
  }
}

// Health check endpoint
app.get('/health', (req, res) => {
  res.json({ status: 'running', phone: 'connected' });
});

// Start server
app.listen(PORT, () => {
  console.log(`
╔══════════════════════════════════════════╗
║  🤖 AI Phone Agent Server Running!      ║
║  Port: ${PORT}                            ║
║                                          ║
║  Phone se connect karne ke liye:         ║
║  1. Lynk app install karo                ║
║  2. QR code scan karo                    ║
║  3. Call karo aur AI se baat karo!       ║
╚══════════════════════════════════════════╝
  `);
});
