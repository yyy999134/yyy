from flask import Flask, request, jsonify
import pandas as pd
from datetime import datetime, timedelta
import logging
import requests
import json

app = Flask(__name__)
logging.basicConfig(level=logging.INFO)

def fetch_stock_data_from_yahoo(symbol, days=30):
    """直接从Yahoo Finance获取股票历史数据"""
    try:
        end_date = datetime.now()
        start_date = end_date - timedelta(days=days)
        
        # 转换为Unix时间戳（秒）
        start_timestamp = int(start_date.timestamp())
        end_timestamp = int(end_date.timestamp())
        
        # Yahoo Finance API URL
        url = f"https://query1.finance.yahoo.com/v8/finance/chart/{symbol}?period1={start_timestamp}&period2={end_timestamp}&interval=1d"
        
        headers = {
            "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
        }
        
        response = requests.get(url, headers=headers)
        response.raise_for_status()
        
        data = response.json()
        
        # 解析数据
        chart = data.get('chart', {})
        result = chart.get('result', [])
        
        if not result:
            return None, "No data found"
        
        result = result[0]
        timestamps = result.get('timestamp', [])
        indicators = result.get('indicators', {})
        quote = indicators.get('quote', [])
        
        if not quote or not timestamps:
            return None, "No quote data found"
        
        quote = quote[0]
        opens = quote.get('open', [])
        highs = quote.get('high', [])
        lows = quote.get('low', [])
        closes = quote.get('close', [])
        volumes = quote.get('volume', [])
        
        stock_data = []
        for i in range(len(timestamps)):
            date = datetime.fromtimestamp(timestamps[i]).strftime("%Y-%m-%d")
            stock_data.append({
                "date": date,
                "open": float(opens[i]) if opens[i] else None,
                "high": float(highs[i]) if highs[i] else None,
                "low": float(lows[i]) if lows[i] else None,
                "close": float(closes[i]) if closes[i] else None,
                "volume": int(volumes[i]) if volumes[i] else 0,
                "adjClose": float(closes[i]) if closes[i] else None
            })
        
        return stock_data, None
    
    except Exception as e:
        logging.error(f"Error fetching data: {str(e)}")
        return None, str(e)

def fetch_stock_info(symbol):
    """获取股票基本信息"""
    try:
        url = f"https://query1.finance.yahoo.com/v11/finance/quoteSummary/{symbol}?modules=assetProfile,summaryDetail"
        
        headers = {
            "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"
        }
        
        response = requests.get(url, headers=headers)
        response.raise_for_status()
        
        data = response.json()
        summary = data.get('quoteSummary', {}).get('result', [])
        
        if not summary:
            return {"symbol": symbol, "name": symbol, "sector": "Unknown", "industry": "Unknown"}
        
        summary = summary[0]
        asset_profile = summary.get('assetProfile', {})
        summary_detail = summary.get('summaryDetail', {})
        
        return {
            "symbol": symbol,
            "name": asset_profile.get('longName', symbol),
            "sector": asset_profile.get('sector', 'Unknown'),
            "industry": asset_profile.get('industry', 'Unknown'),
            "marketCap": summary_detail.get('marketCap', {}).get('raw', 0),
            "peRatio": summary_detail.get('trailingPE', {}).get('raw', 0),
            "dividendYield": summary_detail.get('dividendYield', {}).get('raw', 0),
            "beta": summary_detail.get('beta', {}).get('raw', 1.0),
            "fiftyTwoWeekHigh": summary_detail.get('fiftyTwoWeekHigh', {}).get('raw', 0),
            "fiftyTwoWeekLow": summary_detail.get('fiftyTwoWeekLow', {}).get('raw', 0)
        }
    
    except Exception as e:
        logging.error(f"Error fetching info: {str(e)}")
        return {"symbol": symbol, "name": symbol, "sector": "Unknown", "industry": "Unknown", "error": str(e)}

@app.route('/api/stock/<symbol>', methods=['GET'])
def stock_data(symbol):
    """获取股票历史数据"""
    days = int(request.args.get('days', 30))
    data, error = fetch_stock_data_from_yahoo(symbol.upper(), days)
    
    if error:
        return jsonify({"success": False, "symbol": symbol.upper(), "error": error}), 400
    
    return jsonify({
        "success": True,
        "symbol": symbol.upper(),
        "data": data,
        "count": len(data),
        "source": "Yahoo Finance (real data)"
    })

@app.route('/api/stock/<symbol>/info', methods=['GET'])
def stock_info(symbol):
    """获取股票基本信息"""
    info = fetch_stock_info(symbol.upper())
    
    if "error" in info:
        return jsonify({"success": False, "error": info["error"]}), 400
    
    return jsonify({"success": True, "data": info})

@app.route('/api/stocks', methods=['POST'])
def batch_stock_data():
    """批量获取股票数据"""
    data = request.get_json()
    symbols = data.get('symbols', [])
    days = data.get('days', 30)
    
    results = []
    for symbol in symbols:
        stock_data, error = fetch_stock_data_from_yahoo(symbol.upper(), days)
        if stock_data:
            results.append({
                "symbol": symbol.upper(),
                "data": stock_data,
                "count": len(stock_data),
                "success": True
            })
        else:
            results.append({
                "symbol": symbol.upper(),
                "error": error,
                "success": False
            })
    
    return jsonify({
        "results": results,
        "total": len(symbols),
        "success": sum(1 for r in results if r['success']),
        "failed": sum(1 for r in results if not r['success'])
    })

@app.route('/health', methods=['GET'])
def health_check():
    return jsonify({"status": "ok", "source": "Yahoo Finance Direct API"})

if __name__ == '__main__':
    app.run(host='0.0.0.0', port=5000, debug=True)
