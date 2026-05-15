<template>
  <div class="chat-container">
    <div class="chat-header">
      <div class="chat-title">
        <MessageCircle :size="20" />
        <h2>智能助手</h2>
      </div>
      <button class="btn btn-secondary" @click="clearChat">
        <RefreshCw :size="14" />
        清空对话
      </button>
    </div>
    
    <div ref="chatMessagesRef" class="chat-messages">
      <div class="welcome-message">
        <Star :size="32" class="text-blue" />
        <p>您好！我是您的股票分析助手。</p>
        <p>您可以询问：</p>
        <ul>
          <li>"查看 AAPL 的股票数据"</li>
          <li>"分析 MSFT 的投资价值"</li>
          <li>"给我推荐一只股票"</li>
          <li>"GOOGL 的技术指标"</li>
          <li>"根据当前行情，10万本金，保守型投资策略"</li>
        </ul>
      </div>
      
      <div 
        v-for="(message, index) in messages" 
        :key="index"
        :class="['message-item', message.type]"
      >
        <div class="message-avatar">
          <User v-if="message.type === 'user'" :size="20" />
          <Bot v-else :size="20" />
        </div>
        <div class="message-content">
          <div class="message-text">{{ message.text }}</div>
          <div v-if="message.data" class="message-data">
            <div v-if="message.data.type === 'stock'">
              <div class="stock-card">
                <div class="stock-header">
                  <span class="stock-symbol">{{ message.data.symbol }}</span>
                  <span :class="['stock-change', message.data.change >= 0 ? 'text-success' : 'text-danger']">
                    {{ message.data.change >= 0 ? '+' : '' }}{{ message.data.change.toFixed(2) }}%
                  </span>
                </div>
                <div class="stock-price">${{ message.data.price.toFixed(2) }}</div>
                <div class="stock-info">
                  <div>开盘: ${{ message.data.open?.toFixed(2) }}</div>
                  <div>最高: ${{ message.data.high?.toFixed(2) }}</div>
                  <div>最低: ${{ message.data.low?.toFixed(2) }}</div>
                  <div>成交量: {{ formatVolume(message.data.volume) }}</div>
                </div>
              </div>
            </div>
            <div v-else-if="message.data.type === 'analysis'">
              <div class="analysis-card">
                <div class="analysis-header">
                  <span class="analysis-symbol">{{ message.data.symbol }}</span>
                  <span :class="['badge', `badge-${getRecommendationClass(message.data.recommendation)}`]">
                    {{ getRecommendationText(message.data.recommendation) }}
                  </span>
                </div>
                <div class="analysis-confidence">
                  <span>置信度:</span>
                  <div class="progress">
                    <div 
                      class="progress-bar"
                      :class="getProgressClass(message.data.confidence)"
                      :style="{ width: (message.data.confidence * 100) + '%' }"
                    ></div>
                  </div>
                  <span>{{ (message.data.confidence * 100).toFixed(0) }}%</span>
                </div>
                <div class="analysis-factors">
                  <span>支持因素:</span>
                  <ul>
                    <li v-for="(factor, i) in message.data.factors" :key="i">
                      <Check :size="12" /> {{ factor }}
                    </li>
                  </ul>
                </div>
              </div>
            </div>
            <div v-else-if="message.data.type === 'recommendation'">
              <div class="recommendation-card">
                <h4>📈 推荐策略</h4>
                <div v-for="(rec, i) in message.data.stocks" :key="i" class="rec-item">
                  <span class="rec-symbol">{{ rec.symbol }}</span>
                  <span :class="['rec-action', rec.action.toLowerCase()]">{{ rec.action }}</span>
                  <span class="rec-reason">{{ rec.reason }}</span>
                </div>
              </div>
            </div>
            <div v-else-if="message.data.type === 'investmentStrategy'">
              <div class="strategy-card">
                <div class="strategy-content">{{ message.data.content }}</div>
              </div>
            </div>
          </div>
          <div class="message-time">{{ message.time }}</div>
        </div>
      </div>
      
      <div v-if="isTyping" class="typing-indicator">
        <Bot :size="20" />
        <span>正在分析...</span>
      </div>
    </div>
    
    <div class="chat-input">
      <input 
        v-model="inputMessage" 
        type="text" 
        placeholder="输入您的问题，例如：查看 AAPL 的股票数据..."
        @keyup.enter="sendMessage"
      />
      <button class="btn btn-primary" @click="sendMessage">
        <Send :size="16" />
      </button>
    </div>
  </div>
</template>

<script setup>
import { ref, nextTick, onMounted } from 'vue';
import { MessageCircle, RefreshCw, User, Bot, Star, Send, Check } from 'lucide-vue-next';
import { useChat } from '../composables/useChat';

const {
  availableSymbols,
  messages,
  isTyping,
  loadAvailableSymbols,
  formatVolume,
  getRecommendationClass,
  getRecommendationText,
  getProgressClass,
  sendMessage: sendChatMessage,
  clearMessages
} = useChat();

const inputMessage = ref('');
const chatMessagesRef = ref(null);

onMounted(() => {
  loadAvailableSymbols();
});

const sendMessage = async () => {
  const message = inputMessage.value.trim();
  if (!message) return;
  inputMessage.value = '';
  await sendChatMessage(message);
  await nextTick();
  scrollToBottom();
};
const scrollToBottom = () => {
  if (chatMessagesRef.value) {
    chatMessagesRef.value.scrollTop = chatMessagesRef.value.scrollHeight;
  }
};
const clearChat = () => {
  clearMessages();
};
</script>

<style scoped>
.chat-container {
  height: 100%;
  display: flex;
  flex-direction: column;
  background-color: var(--bg-primary);
}

.chat-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  border-bottom: 1px solid var(--border-color);
}

.chat-title {
  display: flex;
  align-items: center;
  gap: 10px;
}

.chat-title h2 {
  font-size: 18px;
  font-weight: 600;
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.welcome-message {
  text-align: center;
  padding: 32px;
  background-color: var(--bg-secondary);
  border-radius: 8px;
  border: 1px solid var(--border-color);
}

.welcome-message p {
  margin: 8px 0;
}

.welcome-message ul {
  text-align: left;
  margin: 16px auto 0;
  max-width: 300px;
  list-style: none;
  padding: 0;
}

.welcome-message li {
  padding: 6px 0;
  color: var(--text-secondary);
}

.message-item {
  display: flex;
  gap: 10px;
  animation: fadeIn 0.3s ease;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(10px); }
  to { opacity: 1; transform: translateY(0); }
}

.message-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.user .message-avatar {
  background-color: var(--bg-tertiary);
  color: var(--text-secondary);
}

.bot .message-avatar {
  background-color: #007acc;
  color: white;
}

.message-content {
  flex: 1;
}

.message-text {
  padding: 10px 14px;
  border-radius: 8px;
  line-height: 1.5;
  word-break: break-word;
}

.user .message-text {
  background-color: #007acc;
  color: white;
  border-radius: 14px 14px 4px 14px;
}

.bot .message-text {
  background-color: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 14px 14px 14px 4px;
}

.message-data {
  margin-top: 12px;
}

.message-time {
  font-size: 11px;
  color: var(--text-muted);
  margin-top: 4px;
  padding-left: 4px;
}

.stock-card {
  background-color: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 8px;
  padding: 16px;
}

.stock-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.stock-symbol {
  font-size: 18px;
  font-weight: 700;
}

.stock-change {
  font-weight: 600;
}

.stock-price {
  font-size: 28px;
  font-weight: 700;
  margin-bottom: 12px;
}

.stock-info {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 8px;
  font-size: 12px;
  color: var(--text-secondary);
}

.analysis-card {
  background-color: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 8px;
  padding: 16px;
}

.analysis-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.analysis-symbol {
  font-size: 16px;
  font-weight: 600;
}

.analysis-confidence {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
  font-size: 12px;
}

.analysis-confidence .progress {
  flex: 1;
  max-width: 150px;
}

.analysis-factors {
  font-size: 12px;
}

.analysis-factors ul {
  list-style: none;
  padding: 0;
  margin: 8px 0 0;
}

.analysis-factors li {
  padding: 4px 0;
  display: flex;
  align-items: center;
  gap: 6px;
  color: var(--text-secondary);
}

.recommendation-card {
  background-color: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 8px;
  padding: 16px;
}

.recommendation-card h4 {
  margin: 0 0 12px;
}

.rec-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 0;
  border-bottom: 1px solid var(--border-color);
}

.rec-item:last-child {
  border-bottom: none;
}

.rec-symbol {
  font-weight: 600;
  width: 60px;
}

.rec-action {
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 600;
}

.rec-action.buy {
  background-color: rgba(46, 125, 50, 0.15);
  color: #2e7d32;
}

.rec-action.sell {
  background-color: rgba(198, 40, 40, 0.15);
  color: #c62828;
}

.rec-action.持有 {
  background-color: rgba(255, 152, 0, 0.15);
  color: #ff9800;
}

.rec-action.观望 {
  background-color: rgba(158, 158, 158, 0.15);
  color: #9e9e9e;
}

.rec-reason {
  font-size: 12px;
  color: var(--text-secondary);
}

.strategy-card {
  background-color: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 8px;
  padding: 16px;
}

.strategy-content {
  font-size: 13px;
  line-height: 1.8;
  white-space: pre-wrap;
  word-break: break-all;
}

.typing-indicator {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 14px;
  background-color: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 14px;
  color: var(--text-secondary);
}

.chat-input {
  display: flex;
  gap: 8px;
  padding: 12px 16px;
  border-top: 1px solid var(--border-color);
}

.chat-input input {
  flex: 1;
  padding: 10px 14px;
  border: 1px solid var(--border-color);
  border-radius: 8px;
  background-color: var(--bg-secondary);
  outline: none;
}

.chat-input input:focus {
  border-color: #007acc;
}
</style>