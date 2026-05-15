<template>
  <div class="strategy-management">
    <div class="management-header">
      <div class="header-title">
        <BookOpen :size="20" />
        <h2>策略管理</h2>
      </div>
      <button v-if="isAdmin" class="btn btn-primary" @click="showAddModal = true">
        <Plus :size="14" />
        添加策略
      </button>
    </div>
    
    <div class="grid grid-2">
      <div class="card">
        <div class="card-header">
          <span class="card-title">策略列表</span>
          <div class="search-box">
            <Search :size="14" />
            <input type="text" v-model="searchQuery" placeholder="搜索策略..." />
          </div>
        </div>
        <div class="strategy-list">
          <div 
            v-for="strategy in paginatedStrategies" 
            :key="strategy.id"
            :class="['strategy-item', { 'strategy-item-active': selectedStrategy?.id === strategy.id }]"
            @click="selectStrategy(strategy)"
          >
            <div class="strategy-info">
              <span class="strategy-name">{{ strategy.name }}</span>
              <span :class="['strategy-type', strategy.type.toLowerCase()]">{{ getTypeText(strategy.type) }}</span>
            </div>
            <div class="strategy-actions" v-if="isAdmin">
              <button class="action-btn" @click.stop="editStrategy(strategy)">
                <Edit :size="14" />
              </button>
              <button class="action-btn" @click.stop="deleteStrategy(strategy.id)">
                <Trash2 :size="14" />
              </button>
            </div>
          </div>
        </div>
        <div class="pagination-controls" v-if="totalPages > 1">
          <div class="page-size-selector">
            <span>每页显示:</span>
            <select v-model="pageSize" @change="currentPage = 1">
              <option :value="3">3条</option>
              <option :value="5">5条</option>
              <option :value="10">10条</option>
            </select>
          </div>
          <div class="page-nav">
            <button :disabled="currentPage === 1" @click="currentPage = 1">首页</button>
            <button :disabled="currentPage === 1" @click="currentPage--">上一页</button>
            <span>第 {{ currentPage }} / {{ totalPages }} 页</span>
            <button :disabled="currentPage === totalPages" @click="currentPage++">下一页</button>
            <button :disabled="currentPage === totalPages" @click="currentPage = totalPages">末页</button>
          </div>
        </div>
      </div>
      
      <div class="card">
        <div class="card-header">
          <span class="card-title">{{ selectedStrategy ? '策略详情' : '选择策略' }}</span>
        </div>
        <div v-if="selectedStrategy" class="strategy-details">
          <div class="detail-row">
            <span class="detail-label">名称</span>
            <span class="detail-value">{{ selectedStrategy.name }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">类型</span>
            <span :class="['detail-value', `text-${getTypeColor(selectedStrategy.type)}`]">{{ getTypeText(selectedStrategy.type) }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">描述</span>
            <p class="detail-value">{{ selectedStrategy.description }}</p>
          </div>
          <div class="detail-row">
            <span class="detail-label">参数</span>
            <pre class="params-pre">{{ formatParams(selectedStrategy.params) }}</pre>
          </div>
          <div class="detail-row">
            <span class="detail-label">创建时间</span>
            <span class="detail-value">{{ formatDate(selectedStrategy.createdAt) }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">更新时间</span>
            <span class="detail-value">{{ formatDate(selectedStrategy.updatedAt) }}</span>
          </div>
        </div>
        <div v-else class="empty-selection">
          <BookOpen :size="48" class="text-muted" />
          <p>选择策略查看详情</p>
        </div>
      </div>
    </div>
    
    <div v-if="showAddModal" class="modal-overlay" @click.self="closeModal">
      <div class="modal-content">
        <div class="modal-header">
          <span class="modal-title">{{ editingStrategy ? '编辑策略' : '添加新策略' }}</span>
          <button class="modal-close" @click="closeModal">
            <X :size="16" />
          </button>
        </div>
        <div class="modal-body">
          <div class="form-group">
            <label>名称</label>
            <input 
              v-model="formData.name" 
              type="text" 
              placeholder="策略名称"
              required
            />
          </div>
          <div class="form-group">
            <label>类型</label>
            <select v-model="formData.type">
              <option value="TECHNICAL">技术分析</option>
              <option value="FUNDAMENTAL">基本面分析</option>
              <option value="SENTIMENT">情绪分析</option>
              <option value="ENSEMBLE">集成策略</option>
            </select>
          </div>
          <div class="form-group">
            <label>描述</label>
            <textarea 
              v-model="formData.description" 
              rows="3" 
              placeholder="策略描述"
            ></textarea>
          </div>
          <div class="form-group">
            <label>参数 (JSON)</label>
            <textarea 
              v-model="formData.params" 
              rows="4" 
              placeholder='{"param1": "value1"}'
            ></textarea>
          </div>
        </div>
        <div class="modal-footer">
          <button class="btn btn-secondary" @click="closeModal">取消</button>
          <button class="btn btn-primary" @click="saveStrategy">保存</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue';
import { BookOpen, Plus, Search, Edit, Trash2, X } from 'lucide-vue-next';
import { strategyApi, apiClient } from '../services/api';

const strategies = ref([]);
const isAdmin = ref(false);

const loadStrategies = async () => {
  try {
    const response = await strategyApi.getAllStrategies();
    if (response.data && Array.isArray(response.data)) {
      strategies.value = response.data;
    }
  } catch (e) {
    console.error('Failed to load strategies:', e);
  }
};

const checkAdmin = () => {
  const token = localStorage.getItem('token');
  if (token) {
    try {
      const payload = JSON.parse(atob(token.split('.')[1]));
      isAdmin.value = payload.role === 'ADMIN';
    } catch (e) {
      isAdmin.value = false;
    }
  }
};

onMounted(() => {
  checkAdmin();
  loadStrategies();
});

const searchQuery = ref('');
const selectedStrategy = ref(null);
const showAddModal = ref(false);
const editingStrategy = ref(null);
const currentPage = ref(1);
const pageSize = ref(5);
const formData = ref({
  name: '',
  type: 'TECHNICAL',
  description: '',
  params: '{}'
});

const filteredStrategies = computed(() => {
  if (!searchQuery.value) return strategies.value;
  const query = searchQuery.value.toLowerCase();
  return strategies.value.filter(s => 
    s.name.toLowerCase().includes(query) || 
    s.type.toLowerCase().includes(query)
  );
});

const totalPages = computed(() => Math.ceil(filteredStrategies.value.length / pageSize.value) || 1);

const paginatedStrategies = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value;
  const end = start + pageSize.value;
  return filteredStrategies.value.slice(start, end);
});

const selectStrategy = (strategy) => {
  selectedStrategy.value = strategy;
};

const getTypeColor = (type) => {
  switch(type) {
    case 'TECHNICAL': return 'blue';
    case 'FUNDAMENTAL': return 'green';
    case 'SENTIMENT': return 'orange';
    case 'ENSEMBLE': return 'purple';
    default: return 'gray';
  }
};

const getTypeText = (type) => {
  switch(type) {
    case 'MA_CROSS': return '均线交叉';
    case 'RSI_OS': return 'RSI超买超卖';
    case 'MACD': return 'MACD策略';
    case 'ENSEMBLE': return '集成策略';
    default: return type;
  }
};

const formatParams = (params) => {
  try {
    return JSON.stringify(JSON.parse(params), null, 2);
  } catch {
    return params;
  }
};

const formatDate = (dateStr) => {
  if (!dateStr) return 'N/A';
  const date = new Date(dateStr);
  return date.toLocaleString('zh-CN', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  });
};

const editStrategy = (strategy) => {
  editingStrategy.value = strategy;
  formData.value = {
    name: strategy.name,
    type: strategy.type,
    description: strategy.description,
    params: strategy.params
  };
  showAddModal.value = true;
};

const deleteStrategy = async (id) => {
  if (confirm('确定要删除此策略吗？')) {
    try {
      await strategyApi.deleteStrategy(id);
      if (selectedStrategy.value?.id === id) {
        selectedStrategy.value = null;
      }
      await loadStrategies();
    } catch (error) {
      console.error('删除策略失败:', error);
    }
  }
};

const closeModal = () => {
  showAddModal.value = false;
  editingStrategy.value = null;
  formData.value = {
    name: '',
    type: 'TECHNICAL',
    description: '',
    params: '{}'
  };
};

const saveStrategy = async () => {
  try {
    if (editingStrategy.value) {
      await strategyApi.updateStrategy(editingStrategy.value.id, formData.value);
    } else {
      await strategyApi.createStrategy(formData.value);
    }
    closeModal();
    await loadStrategies();
  } catch (error) {
    console.error('保存策略失败:', error);
  }
};
</script>

<style scoped>
.strategy-management {
  animation: fadeIn 0.3s ease;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(10px); }
  to { opacity: 1; transform: translateY(0); }
}

.management-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.header-title {
  display: flex;
  align-items: center;
  gap: 10px;
}

.header-title h2 {
  font-size: 18px;
  font-weight: 600;
}

.strategy-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  max-height: 400px;
  overflow-y: auto;
}

.strategy-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px;
  background-color: var(--bg-tertiary);
  border-radius: 8px;
  cursor: pointer;
  transition: background-color 0.2s;
}

.strategy-item:hover {
  background-color: var(--bg-hover);
}

.strategy-item-active {
  background-color: var(--bg-active);
}

.strategy-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.strategy-name {
  font-size: 13px;
  font-weight: 500;
}

.strategy-type {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 4px;
  text-align: center;
  width: 70px;
  flex-shrink: 0;
  white-space: nowrap;
}

.strategy-type.ma_cross {
  background-color: rgba(59, 130, 246, 0.3);
  color: #60a5fa;
  font-weight: 500;
}

.strategy-type.rsi_os {
  background-color: rgba(16, 185, 129, 0.3);
  color: #34d399;
  font-weight: 500;
}

.strategy-type.macd {
  background-color: rgba(249, 115, 22, 0.3);
  color: #fb923c;
  font-weight: 500;
}

.strategy-type.ensemble {
  background-color: rgba(168, 85, 247, 0.3);
  color: #a78bfa;
  font-weight: 500;
}

.strategy-actions {
  display: flex;
  gap: 4px;
  opacity: 0;
  transition: opacity 0.2s;
}

.strategy-item:hover .strategy-actions {
  opacity: 1;
}

.action-btn {
  background: none;
  border: none;
  color: var(--text-muted);
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
  transition: color 0.2s, background-color 0.2s;
}

.action-btn:hover {
  color: var(--text-primary);
  background-color: var(--bg-primary);
}

.search-box {
  display: flex;
  align-items: center;
  background-color: var(--bg-tertiary);
  border-radius: 4px;
  padding: 4px 8px;
  gap: 8px;
  width: 200px;
}

.search-box input {
  flex: 1;
  background: none;
  border: none;
  outline: none;
  padding: 0;
  font-size: 12px;
}

.strategy-details {
  padding: 12px;
}

.detail-row {
  margin-bottom: 16px;
}

.detail-label {
  font-size: 12px;
  color: var(--text-secondary);
  display: block;
  margin-bottom: 4px;
}

.detail-value {
  font-size: 13px;
}

.params-pre {
  background-color: var(--bg-primary);
  padding: 12px;
  border-radius: 4px;
  font-family: 'Consolas', monospace;
  font-size: 12px;
  overflow-x: auto;
  white-space: pre-wrap;
}

.empty-selection {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 400px;
  color: var(--text-muted);
}

.empty-selection p {
  margin-top: 12px;
}

.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-color: rgba(0, 0, 0, 0.7);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.modal-content {
  background-color: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 8px;
  width: 480px;
  max-width: 90%;
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  border-bottom: 1px solid var(--border-color);
}

.modal-title {
  font-size: 14px;
  font-weight: 600;
}

.modal-close {
  background: none;
  border: none;
  color: var(--text-muted);
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
  transition: color 0.2s;
}

.modal-close:hover {
  color: var(--text-primary);
}

.modal-body {
  padding: 16px;
}

.form-group {
  margin-bottom: 16px;
}

.form-group label {
  font-size: 12px;
  color: var(--text-secondary);
  display: block;
  margin-bottom: 6px;
}

.form-group input,
.form-group select,
.form-group textarea {
  width: 100%;
}

.form-group textarea {
  resize: vertical;
}

.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  padding: 16px;
  border-top: 1px solid var(--border-color);
}

.pagination-controls {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px;
  border-top: 1px solid var(--border-color);
  margin-top: 8px;
}

.page-size-selector {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: var(--text-secondary);
}

.page-size-selector select {
  background-color: var(--bg-tertiary);
  border: 1px solid var(--border-color);
  border-radius: 4px;
  padding: 4px 8px;
  font-size: 12px;
  color: var(--text-primary);
}

.page-nav {
  display: flex;
  align-items: center;
  gap: 8px;
}

.page-nav button {
  background-color: var(--bg-tertiary);
  border: 1px solid var(--border-color);
  border-radius: 4px;
  padding: 4px 8px;
  font-size: 12px;
  color: var(--text-primary);
  cursor: pointer;
  transition: background-color 0.2s;
}

.page-nav button:hover:not(:disabled) {
  background-color: var(--bg-hover);
}

.page-nav button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.page-nav span {
  font-size: 12px;
  color: var(--text-secondary);
}
</style>