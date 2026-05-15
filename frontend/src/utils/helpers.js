export const formatCurrency = (value, decimals = 2) => {
  if (value === null || value === undefined) return '-';
  return `$${value.toFixed(decimals)}`;
};

export const formatPercent = (value, decimals = 2) => {
  if (value === null || value === undefined) return '-';
  return `${value >= 0 ? '+' : ''}${value.toFixed(decimals)}%`;
};

export const formatVolume = (volume) => {
  if (!volume || volume === 0) return 'N/A';
  
  if (volume >= 1000000) {
    return `${(volume / 1000000).toFixed(2)}M`;
  } else if (volume >= 1000) {
    return `${(volume / 1000).toFixed(1)}K`;
  }
  
  return volume.toString();
};

export const formatDate = (dateStr, format = 'short') => {
  if (!dateStr) return 'N/A';
  
  const date = new Date(dateStr);
  
  if (format === 'short') {
    return date.toLocaleDateString('en-US', {
      month: 'short',
      day: 'numeric'
    });
  }
  
  if (format === 'long') {
    return date.toLocaleDateString('en-US', {
      year: 'numeric',
      month: 'short',
      day: 'numeric',
      hour: '2-digit',
      minute: '2-digit'
    });
  }
  
  return date.toISOString().split('T')[0];
};

export const getRecommendationColor = (recommendation) => {
  switch (recommendation) {
    case 'BUY': return 'text-success';
    case 'SELL': return 'text-danger';
    case 'HOLD': return 'text-warning';
    default: return 'text-muted';
  }
};

export const getConfidenceLevel = (confidence) => {
  if (confidence >= 0.7) return 'high';
  if (confidence >= 0.4) return 'medium';
  return 'low';
};

export const calculatePercentageChange = (current, previous) => {
  if (!previous || previous === 0) return 0;
  return ((current - previous) / previous) * 100;
};

export const debounce = (func, wait) => {
  let timeout;
  return function executedFunction(...args) {
    const later = () => {
      clearTimeout(timeout);
      func(...args);
    };
    clearTimeout(timeout);
    timeout = setTimeout(later, wait);
  };
};

export const throttle = (func, limit) => {
  let inThrottle;
  return function executedFunction(...args) {
    if (!inThrottle) {
      func(...args);
      inThrottle = true;
      setTimeout(() => (inThrottle = false), limit);
    }
  };
};