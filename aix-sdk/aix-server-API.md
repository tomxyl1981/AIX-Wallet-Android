

# AIX SuperWallet API 文档

本文档提供了 AIX SuperWallet 应用后端 API 的全面文档，这是一个基于 Protocol Buffers (protobuf) 的接口，与运行在 `http://104.129.182.5:6789` 的服务器通信。

## 架构概述

- **协议**：使用 Protocol Buffers (protobuf) 进行消息序列化
- **服务器**：default peer 104.129.183.104:8220
- 运行在 `http://104.129.182.5:6789` 的服务器


## API 端点

### 1. 获取支持的币种

获取所有支持的加密货币信息。

**端点：** `GET /getSupportedCoins`

**请求：** 无（空请求体）

**响应 (JSON)：**
```json
{
  "AIX": {
    "nameInChinese": "AIX",
    "nameInEnglish": "AIX",
    "symbol": "AIX",
    "logoURL": "/static/aix.logo.png",
    "webInterfacePort": "8230"
  },
  "BTC": {
    "nameInChinese": "比特币",
    "nameInEnglish": "Bitcoin",
    "symbol": "BTC",
    "logoURL": "/static/btc.logo.png",
    "webInterfacePort": "8331"
  },
  "SKY": {
    "nameInChinese": "天空币",
    "nameInEnglish": "Skycoin",
    "symbol": "SKY",
    "logoURL": "/static/sky.logo.png",
    "webInterfacePort": "8430"
  }
}
```

### 2. 获取余额

获取指定币种和地址的余额。

**端点：** `GET /{coinType}/getBalance`

**查询参数：**
- `addrs`：以逗号分隔的地址列表

**示例请求：**
```
GET /BTC/getBalance?addrs=1A1zP1eP5QGefi2DMPTfTL5SLmv7DivfNa,1BvBMSEYstWetqTFn5Au4m4GFg7xJaNVN2
```

**响应 (JSON)：**
```json
{
  "confirmed": {
    "coins": 5000000,
    "hours": 142744
  },
  "predicted": {
    "coins": 5000000,
    "hours": 142744
  }
}
```

### 3. 获取未花费输出 (UTXOs)

获取指定地址的未花费交易输出。

**端点：** `GET /{coinType}/getOutputs`

**查询参数：**
- `addrs`：以逗号分隔的地址列表

**示例请求：**
```
GET /BTC/getOutputs?addrs=1A1zP1eP5QGefi2DMPTfTL5SLmv7DivfNa
```

**响应 (JSON)：**
```json
{
  "head_outputs": [
    {
      "hash": "f9f7f4c9f1cbd4f5d36b9a42d5a8d2c9b0e0a8d7c9b6a5d4f3e2d1c0b9a8f7e6",
      "time": 1234567890,
      "block_seq": 12345,
      "src_tx": "a1b2c3d4e5f678901234567890abcdef1234567890abcdef1234567890abcdef",
      "owner_address": "1A1zP1eP5QGefi2DMPTfTL5SLmv7DivfNa",
      "coins": "100000000",
      "hours": 5000,
      "spent_block_seq": 0,
      "spent_tx": ""
    }
  ]
}
```

### 4. 注入交易

向网络广播原始交易。

**端点：** `POST /{coinType}/injectTransaction`

**请求头：**
- `Content-Type: application/x-www-form-urlencoded`

**表单数据：**
- `rawtx`：十六进制编码的原始交易数据

**示例请求：**
```
POST /BTC/injectTransaction
Content-Type: application/x-www-form-urlencoded

rawtx=0100000001a1b2c3d4e5f678901234567890abcdef1234567890abcdef1234567890abcdef010000006a47304402207f8b07...
```

**响应 (JSON)：**
```json
{
  "txid": "6f9e9570881e781db8c137c84c111a138e8a2f8f499345124ccf98f0ddf9c12d"
}
```

### 5. 获取交易详情

获取指定交易的详细信息。

**端点：** `GET /{coinType}/transaction`

**查询参数：**
- `txid`：交易ID（哈希）

**示例请求：**
```
GET /BTC/transaction?txid=6f9e9570881e781db8c137c84c111a138e8a2f8f499345124ccf98f0ddf9c12d
```

**响应 (JSON)：**
```json
{
  "transaction": {
    "length": 225,
    "type": 0,
    "txid": "6f9e9570881e781db8c137c84c111a138e8a2f8f499345124ccf98f0ddf9c12d",
    "inner_hash": "0000000000000000000000000000000000000000000000000000000000000000",
    "sigs": [
      "304402207f8b07..."
    ],
    "inputs": [
      "a1b2c3d4e5f678901234567890abcdef1234567890abcdef1234567890abcdef"
    ],
    "outputs": [
      {
        "uxid": "b2c3d4e5f678901234567890abcdef1234567890abcdef1234567890abcdef01",
        "dst": "1BvBMSEYstWetqTFn5Au4m4GFg7xJaNVN2",
        "coins": "1000000",
        "hours": 100
      }
    ]
  },
  "status": {
    "confirmed": true,
    "block_seq": 12345,
    "height": 12345
  }
}
```



## 错误处理

### 常见错误响应：

1. **无效的币种类型**
   ```
   invalid coin type
   ```

2. **无效的地址**
   ```
   invalid address
   ```

3. **余额不足**
   ```
   insufficient balance
   ```

4. **交易错误**
   ```
   transaction error: [details]
   ```

## 注意事项

1. 所有金额均以加密货币的最小单位表示（例如，BTC 以聪为单位）。
2. API 在实际实现中使用 protobuf 进行消息序列化。
3. 服务器运行在 `http://104.129.182.5:6789`。
4. android 移动应用通过编译的 aix-wallet-fullnode-1.0.0.jar 与此服务器通信。
