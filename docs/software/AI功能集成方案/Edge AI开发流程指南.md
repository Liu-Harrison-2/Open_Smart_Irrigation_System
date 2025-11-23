# Edge AI自主灌溉决策 - 项目驱动开发流程

## 🎯 项目总体流程

### 开发前准备
1. **明确目标**：让ESP32能够根据传感器数据自动决定是否灌溉
2. **理解现状**：你已有Spring Boot后端 + 设备管理，现在要加入AI决策
3. **确定范围**：只做最核心的灌溉决策，不追求复杂算法
4. **准备心态**：边做边学，遇到问题就解决，不要被理论吓到

### 整体开发路径
```
数据准备  →  模型训练   →  规则提取  →  硬件部署  →  系统集成  → 测试优化
   ↓           ↓           ↓           ↓           ↓           ↓
 模拟数据    决策树模型   if-else规则   ESP32代码   后端API    端到端测试
```

## 📚 项目涉及的核心知识

### 1. 机器学习基础（30%的时间）
- **决策树算法**：像人类思维的if-else判断树
- **训练数据**：教机器学习的例子（输入→输出）
- **特征工程**：选择和处理输入参数
- **模型评估**：判断机器学得好不好

### 2. Python数据处理（25%的时间）
- **Pandas**：处理表格数据（像Excel但更强大）
- **Scikit-learn**：机器学习工具库
- **数据可视化**：用图表理解数据和模型

### 3. 嵌入式编程（25%的时间）
- **Arduino编程**：ESP32的开发语言
- **传感器读取**：获取土壤湿度、温度等数据
- **继电器控制**：控制水泵开关

### 4. 系统集成（20%的时间）
- **Spring Boot API**：为AI功能添加后端接口
- **MQTT通信**：设备与服务器的数据传输
- **数据库存储**：记录AI决策日志

## 🔍 每个步骤的设计原理

### 为什么从数据开始？
**原理**：机器学习 = 从数据中找规律
- 没有数据，机器无法学习
- 数据质量决定模型效果
- 先用模拟数据快速验证想法，再用真实数据优化

### 为什么选择决策树？
**原理**：最适合初学者和嵌入式设备
- **可解释性强**：能看懂机器的决策过程
- **计算简单**：ESP32能轻松运行
- **不需要大量数据**：几百条数据就能训练
- **容易转换**：可以直接写成if-else代码

### 为什么要可视化模型？
**原理**：理解比记忆更重要
- 看到决策树的结构，理解AI如何思考
- 发现模型的问题（比如过度依赖某个特征）
- 为转换成嵌入式代码做准备

### 为什么转换成简单规则？
**原理**：嵌入式设备资源有限
- ESP32内存小，不能运行复杂模型
- if-else规则执行速度快
- 便于调试和修改

### 为什么要系统集成？
**原理**：AI不是孤立的功能
- 需要与现有系统协同工作
- 记录AI决策，便于分析和改进
- 提供远程监控和控制能力

## 开发流程概览

**总时间：2-3周**  
**学习方式：边做边学，以项目为驱动**  
**目标：实现一个能在ESP32上运行的简单灌溉决策模型**

---

## 第1周：数据准备 + 基础学习

### Day 1-2: 环境搭建 + 理论入门

#### 🤔 为什么要先搭建环境？
**原理**：工欲善其事，必先利其器
- Python是机器学习的主流语言，生态丰富
- Anaconda包含了所有需要的科学计算库
- Jupyter让你能边写代码边看结果，适合学习

#### 🛠️ 实际操作
```bash
# 1. 安装Python环境
# 下载Anaconda: https://www.anaconda.com/

# 2. 创建项目环境
conda create -n irrigation-ai python=3.9
conda activate irrigation-ai

# 3. 安装必要库
pip install pandas numpy matplotlib scikit-learn jupyter
```

#### 📚 边学边做的理论知识
**只学你马上要用的：**
- **机器学习是什么**：让计算机从数据中学习规律
- **决策树**：像人类决策一样的if-else规则树
- **训练数据**：教机器学习的例子数据
- **特征**：输入给机器的参数（如土壤湿度、温度）

**学习资源（30分钟快速了解）：**
- B站搜索"机器学习入门 决策树"
- 看1-2个10分钟的视频即可

### Day 3-4: 数据收集和理解

#### 🤔 为什么要生成模拟数据？
**原理**：快速验证想法，降低学习门槛
- 真实传感器数据需要硬件和时间积累
- 模拟数据让你快速理解数据结构和AI流程
- 可以控制数据质量，专注学习算法本身
- 后期可以用真实数据替换，验证模型效果

#### 🛠️ 创建模拟数据
```python
# 创建文件：generate_training_data.py
import pandas as pd
import numpy as np
import random
from datetime import datetime, timedelta

def create_irrigation_data():
    """生成灌溉训练数据"""
    data = []
    
    # 生成1000条数据
    for i in range(1000):
        # 随机生成传感器数据
        soil_humidity = random.uniform(10, 80)  # 土壤湿度 10-80%
        temperature = random.uniform(15, 40)    # 温度 15-40°C
        hour = random.randint(0, 23)           # 小时 0-23
        season = random.randint(0, 3)          # 季节 0-3
        hours_since_last = random.randint(0, 48)  # 距离上次灌溉小时数
        
        # 简单的决策规则（人工制定）
        need_irrigation = 0
        if soil_humidity < 30:  # 土壤湿度低于30%
            if hours_since_last > 6:  # 且6小时内没灌溉过
                if temperature > 25:  # 且温度较高
                    need_irrigation = 1
                elif soil_humidity < 20:  # 或者湿度特别低
                    need_irrigation = 1
        
        data.append({
            'soil_humidity': soil_humidity,
            'temperature': temperature,
            'hour': hour,
            'season': season,
            'hours_since_last_irrigation': hours_since_last,
            'need_irrigation': need_irrigation
        })
    
    return pd.DataFrame(data)

# 生成并保存数据
df = create_irrigation_data()
df.to_csv('irrigation_training_data.csv', index=False)
print(f"生成了{len(df)}条训练数据")
print(f"需要灌溉的数据: {df['need_irrigation'].sum()}条")
print(f"不需要灌溉的数据: {len(df) - df['need_irrigation'].sum()}条")
```

#### 📚 学习要点
- **什么是特征**：soil_humidity, temperature等就是特征
- **什么是标签**：need_irrigation就是我们要预测的标签
- **数据平衡**：正负样本数量要相对均衡

### Day 5-7: 训练第一个模型

#### 🤔 为什么选择决策树作为第一个模型？
**原理**：最适合初学者的机器学习算法
- **直观易懂**：决策过程像人类思维（如果...那么...）
- **无需数据预处理**：不需要标准化、归一化等复杂操作
- **处理混合数据**：同时处理数值型和分类型特征
- **可视化友好**：能画出决策树图，直观理解AI决策
- **嵌入式友好**：最终可转换为简单的if-else规则

#### 🛠️ 训练决策树
```python
# 创建文件：train_model.py
import pandas as pd
from sklearn.tree import DecisionTreeClassifier
from sklearn.model_selection import train_test_split
from sklearn.metrics import accuracy_score, classification_report
import joblib

# 1. 加载数据
df = pd.read_csv('irrigation_training_data.csv')
print("数据概览:")
print(df.head())

# 2. 准备特征和标签
features = ['soil_humidity', 'temperature', 'hour', 'season', 'hours_since_last_irrigation']
X = df[features]  # 特征
y = df['need_irrigation']  # 标签

# 3. 分割训练集和测试集
X_train, X_test, y_train, y_test = train_test_split(X, y, test_size=0.2, random_state=42)

# 4. 训练决策树模型
model = DecisionTreeClassifier(
    max_depth=5,  # 限制树的深度，避免过拟合
    min_samples_split=20,  # 最小分割样本数
    random_state=42
)

model.fit(X_train, y_train)

# 5. 测试模型
y_pred = model.predict(X_test)
accuracy = accuracy_score(y_test, y_pred)

print(f"\n模型准确率: {accuracy:.2f}")
print("\n详细报告:")
print(classification_report(y_test, y_pred))

# 6. 保存模型
joblib.dump(model, 'irrigation_model.pkl')
print("\n模型已保存为 irrigation_model.pkl")

# 7. 测试单个预测
test_data = [[25, 30, 14, 1, 8]]  # [湿度25%, 温度30°C, 14点, 春季, 8小时前灌溉过]
prediction = model.predict(test_data)
print(f"\n测试预测: 输入{test_data[0]} -> 需要灌溉: {bool(prediction[0])}")
```

#### 📚 学习要点
- **训练集vs测试集**：训练集用来教模型，测试集用来考试
- **准确率**：模型预测正确的比例
- **过拟合**：模型记住了训练数据但不能泛化到新数据

---

## 第2周：模型优化 + 部署准备

### Day 8-10: 模型可视化和优化

#### 🤔 为什么要可视化决策树？
**原理**：理解AI的"思维过程"
- **验证逻辑**：检查AI的决策是否符合农业常识
- **发现问题**：找出过拟合、特征重要性等问题
- **优化指导**：为模型调参提供直观依据
- **沟通工具**：向他人解释AI如何工作

#### 🛠️ 可视化你的AI大脑
```python
# 创建文件：visualize_model.py
import matplotlib.pyplot as plt
from sklearn.tree import plot_tree
import joblib

# 加载模型
model = joblib.load('irrigation_model.pkl')

# 可视化决策树
plt.figure(figsize=(15, 10))
plot_tree(model, 
          feature_names=['土壤湿度', '温度', '小时', '季节', '距上次灌溉'],
          class_names=['不灌溉', '灌溉'],
          filled=True,
          rounded=True,
          fontsize=10)
plt.title('灌溉决策树')
plt.savefig('decision_tree.png', dpi=300, bbox_inches='tight')
plt.show()

# 查看特征重要性
feature_importance = model.feature_importances_
features = ['土壤湿度', '温度', '小时', '季节', '距上次灌溉']

print("特征重要性:")
for feature, importance in zip(features, feature_importance):
    print(f"{feature}: {importance:.3f}")
```

#### 📚 学习要点
- **决策树可视化**：能看到模型是如何做决策的
- **特征重要性**：哪些输入参数对决策影响最大

### Day 11-14: 转换为嵌入式代码

#### 🤔 为什么要将模型转换为if-else规则？
**原理**：适应嵌入式设备的资源限制
- **内存限制**：ESP32只有几百KB内存，无法运行复杂模型
- **计算能力**：简单的条件判断比复杂算法快得多
- **实时性要求**：灌溉决策需要快速响应
- **可维护性**：if-else代码容易理解和修改
- **离线运行**：不依赖网络连接，提高系统可靠性

#### 🛠️ 提取决策规则
```python
# 创建文件：extract_rules.py
import joblib
from sklearn.tree import export_text

# 加载模型
model = joblib.load('irrigation_model.pkl')

# 导出决策规则
tree_rules = export_text(model, 
                        feature_names=['soil_humidity', 'temperature', 'hour', 'season', 'hours_since_last'])

print("决策树规则:")
print(tree_rules)

# 手动转换为简单的if-else规则（适合ESP32）
def simple_irrigation_decision(soil_humidity, temperature, hour, season, hours_since_last):
    """
    简化的灌溉决策函数，基于训练好的决策树
    """
    # 这里根据你的决策树可视化结果来写规则
    # 例如：
    if soil_humidity <= 30:
        if hours_since_last > 6:
            if temperature > 25:
                return True  # 需要灌溉
            elif soil_humidity <= 20:
                return True
    
    return False  # 不需要灌溉

# 测试简化规则
test_cases = [
    [25, 30, 14, 1, 8],   # 应该灌溉
    [50, 25, 10, 2, 2],   # 不应该灌溉
    [15, 35, 16, 2, 12],  # 应该灌溉
]

print("\n测试简化规则:")
for case in test_cases:
    result = simple_irrigation_decision(*case)
    print(f"输入: {case} -> 灌溉: {result}")
```

### Day 13-14: ESP32代码实现

#### 🛠️ Arduino代码
```cpp
// 创建文件：irrigation_esp32.ino
// 基于决策树的简单灌溉控制

// 传感器引脚定义
#define SOIL_SENSOR_PIN A0
#define TEMP_SENSOR_PIN 4  // DHT22
#define PUMP_RELAY_PIN 2

// 决策参数
struct IrrigationParams {
  float soil_humidity;
  float temperature;
  int hour;
  int season;
  int hours_since_last;
};

unsigned long last_irrigation_time = 0;

void setup() {
  Serial.begin(115200);
  pinMode(PUMP_RELAY_PIN, OUTPUT);
  digitalWrite(PUMP_RELAY_PIN, LOW);
  
  Serial.println("ESP32灌溉AI系统启动");
}

void loop() {
  // 读取传感器数据
  IrrigationParams params = readSensors();
  
  // AI决策
  bool needIrrigation = makeIrrigationDecision(params);
  
  if (needIrrigation) {
    startIrrigation(30); // 灌溉30秒
  }
  
  // 每分钟检查一次
  delay(60000);
}

IrrigationParams readSensors() {
  IrrigationParams params;
  
  // 读取土壤湿度 (模拟)
  int soilRaw = analogRead(SOIL_SENSOR_PIN);
  params.soil_humidity = map(soilRaw, 0, 4095, 0, 100);
  
  // 读取温度 (简化，实际需要DHT库)
  params.temperature = 25.0; // 这里应该读取真实温度
  
  // 获取当前时间 (简化)
  params.hour = 14; // 这里应该从RTC获取
  params.season = 1; // 春季
  
  // 计算距离上次灌溉的小时数
  params.hours_since_last = (millis() - last_irrigation_time) / 3600000;
  
  return params;
}

bool makeIrrigationDecision(IrrigationParams params) {
  // 基于训练好的决策树的简化规则
  Serial.print("AI决策 - 湿度:");
  Serial.print(params.soil_humidity);
  Serial.print("% 温度:");
  Serial.print(params.temperature);
  Serial.print("°C 距上次:");
  Serial.print(params.hours_since_last);
  Serial.print("h");
  
  if (params.soil_humidity <= 30) {
    if (params.hours_since_last > 6) {
      if (params.temperature > 25) {
        Serial.println(" -> 需要灌溉(高温低湿)");
        return true;
      } else if (params.soil_humidity <= 20) {
        Serial.println(" -> 需要灌溉(极低湿度)");
        return true;
      }
    }
  }
  
  Serial.println(" -> 不需要灌溉");
  return false;
}

void startIrrigation(int seconds) {
  Serial.print("开始灌溉 ");
  Serial.print(seconds);
  Serial.println(" 秒");
  
  digitalWrite(PUMP_RELAY_PIN, HIGH);
  delay(seconds * 1000);
  digitalWrite(PUMP_RELAY_PIN, LOW);
  
  last_irrigation_time = millis();
  Serial.println("灌溉完成");
}
```

---

## 第3周：集成和测试

### Day 15-17: 后端集成

#### 🤔 为什么需要后端集成？
**原理**：AI不是孤立系统，需要与现有架构协同
- **数据记录**：保存AI决策历史，用于分析和改进
- **远程监控**：通过Web界面查看AI决策状态
- **参数调整**：在线修改决策阈值，无需重新烧录硬件
- **系统统一**：与现有用户管理、设备管理集成
- **扩展性**：为未来添加更多AI功能做准备

#### 🛠️ 创建AI模块
在你的Spring Boot项目中添加AI控制器：

```java
// 创建文件：backend/src/main/java/com/strawberry/irrigation/module_ai/controller/AIController.java
@RestController
@RequestMapping("/api/ai")
public class AIController {
    
    @PostMapping("/irrigation/decision")
    public ResponseEntity<Map<String, Object>> makeIrrigationDecision(@RequestBody Map<String, Object> sensorData) {
        // 调用AI决策逻辑
        boolean needIrrigation = aiDecisionService.shouldIrrigate(sensorData);
        
        Map<String, Object> response = new HashMap<>();
        response.put("needIrrigation", needIrrigation);
        response.put("timestamp", System.currentTimeMillis());
        response.put("confidence", 0.85);
        
        return ResponseEntity.ok(response);
    }
}
```

### Day 18-21: 测试和优化

#### 🤔 为什么需要端到端测试？
**原理**：确保整个系统协同工作
- **验证集成**：确保ESP32、后端、数据库都能正常通信
- **性能测试**：检查AI决策的响应时间和准确性
- **边界测试**：测试极端情况下的系统行为
- **用户体验**：确保整个流程对用户友好
- **持续改进**：收集数据，为模型优化提供依据

#### 🛠️ 完整系统测试
1. **模拟传感器数据**测试AI决策
2. **ESP32硬件测试**验证实际控制
3. **后端API测试**确保集成正常
4. **性能测试**检查响应时间

---

## 学习资源推荐

### 📚 理论学习（每天30分钟）
1. **B站视频**：
   - "机器学习入门教程"（看前3集即可）
   - "决策树算法详解"
   - "Python数据分析入门"

2. **在线教程**：
   - 菜鸟教程 - Python基础
   - Scikit-learn官方文档（只看决策树部分）

### 🛠️ 实践技巧
1. **遇到问题先Google**：搜索"python 决策树 例子"
2. **代码报错不要慌**：复制错误信息搜索解决方案
3. **多打印中间结果**：用print()查看数据和模型状态

### 📝 学习笔记建议
每天记录：
- 今天学了什么概念
- 写了什么代码
- 遇到什么问题和解决方法
- 明天要做什么

---

## 成功标准

完成这个流程后，你将拥有：
- ✅ 一个能工作的灌溉决策AI模型
- ✅ 在ESP32上运行的实际代码
- ✅ 与后端系统的集成接口
- ✅ 机器学习的基础理解
- ✅ 项目开发的实际经验

**记住：不要追求完美，先让它工作起来，再慢慢优化！**