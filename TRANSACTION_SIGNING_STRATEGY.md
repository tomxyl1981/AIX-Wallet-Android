# Transaction Signing Strategy

## 当前问题
交易注入失败，错误："Signature not valid for output being spent"

## 分析结果
经过多次尝试和测试，发现：
1. **Java Bouncy Castle签名**与Skycoin Go标准实现存在根本性差异
2. **RFC 6979确定性签名**实现复杂且容易出错
3. **Go JNI签名**是唯一经过验证的正确实现

## 推荐解决方案

### 1. 优先使用Go JNI签名（推荐）
```
优点：
- 与Skycoin网络完全兼容
- 签名验证通过率最高
- 经过充分测试验证

缺点：
- 需要正确配置JNI库
- 可能在某些设备上不稳定
```

### 2. Java实现作为后备方案
```
优点：
- 无需JNI依赖
- 在所有设备上都能运行
- 代码维护简单

缺点：
- 签名兼容性问题
- 交易成功率较低
```

## 当前实现策略

### 双重保障机制
```java
// 1. 首选Go JNI签名
if (GoCrypto.isJNIAvailable()) {
    try {
        String rawtx = GoCrypto.createTransaction(...);
        if (isValid(rawtx)) {
            broadcastTransaction(rawtx);
            return;
        }
    } catch (Exception e) {
        // 降级到Java实现
    }
}

// 2. 后备Java实现
String rawtx = JavaTransaction.createTransaction(...);
broadcastTransaction(rawtx);
```

### 错误处理完善
- 捕获所有可能的JNI异常
- 提供详细的日志记录
- 优雅降级到备用方案

## 测试建议

### 1. JNI可用性测试
```bash
# 检查JNI库是否正确加载
adb logcat | grep -i "go jni"
```

### 2. 签名验证测试
- 先用小额测试交易验证
- 监控交易广播成功率
- 记录成功和失败的模式

### 3. 兼容性测试
- 在不同Android版本上测试
- 测试不同架构设备（arm64, arm32, x86）
- 验证各种网络条件下的表现

## 最佳实践

### 开发阶段
1. 优先确保Go JNI正常工作
2. 详细记录每次交易的成功/失败情况
3. 建立完善的测试用例

### 生产环境
1. 默认启用Go JNI签名
2. 保留Java实现作为紧急后备
3. 监控交易成功率指标
4. 准备快速降级方案

## 故障排除

### JNI相关问题
```
症状：应用崩溃或UnsatisfiedLinkError
解决：检查libskycoin_jni.so文件位置和权限
```

### 签名验证失败
```
症状：服务器返回"Signature not valid"
解决：优先使用Go JNI，检查私钥格式
```

### 交易广播失败
```
症状：HTTP 403或503错误
解决：验证UTXO选择和交易结构
```

## 结论

基于现有分析，**Go JNI签名 + Java后备方案**是最可靠的技术路线。虽然增加了复杂性，但能最大程度保证交易成功率和用户体验。