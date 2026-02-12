# 服务器端交易处理解决方案

## 问题现状
客户端签名一直失败，错误信息："Signature not valid for output being spent"

## 根本原因分析
1. **本地签名不兼容**：Java Bouncy Castle ECDSA实现与Skycoin Go标准存在差异
2. **客户端不是全节点**：无法正确验证区块链状态
3. **签名验证复杂**：涉及复杂的密码学实现

## 正确解决方案
**让服务器处理所有签名和交易创建工作**

### 服务器API接口
通过分析服务器源码，确认以下可用接口：

1. **创建交易**：`POST /AIX/wallet/transaction`
2. **注入交易**：`POST /AIX/injectTransaction`

### 请求格式示例

#### 创建交易请求
```json
{
  "hours_selection": {
    "type": "auto",
    "mode": "share"
  },
  "wallet": {
    "id": "default",
    "password": "",
    "unspents": ["utxo_hash_1", "utxo_hash_2"]
  },
  "to": [
    {
      "address": "recipient_address",
      "coins": "100000000"
    }
  ],
  "change_address": "sender_address"
}
```

#### 注入交易请求
```json
{
  "rawtx": "encoded_transaction_hex_string"
}
```

### 实施步骤

1. **收集UTXO数据**：从服务器获取正确的UTXO列表
2. **构造请求数据**：准备创建交易所需的JSON数据
3. **调用创建接口**：POST到`/AIX/wallet/transaction`
4. **获取编码交易**：从响应中提取`encoded_transaction`
5. **注入交易**：POST到`/AIX/injectTransaction`

### 优势
- ✅ 服务器使用官方Go实现，签名100%正确
- ✅ 无需处理复杂的本地签名逻辑
- ✅ 服务器是全节点，能正确验证区块链状态
- ✅ 简化客户端代码复杂度

### 注意事项
- 需要确保服务器钱包中有足够的UTXO
- 服务器需要正确配置钱包访问权限
- 网络延迟可能影响用户体验

## 结论
这是解决签名问题的最可靠方案，避免了本地签名的所有兼容性问题。