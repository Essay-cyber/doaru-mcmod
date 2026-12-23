# 魔法禁书目录：相位与魔道 (Toaru: Phases & Magic)

> **Minecraft 1.20.1 · Fabric** | Inspired by *A Certain Magical Index (Toaru Majutsu no Index / New Testament / Genesis Testament)*

一款还原《魔法禁书目录》多魔法体系、多方块秘仪祭坛、偶像理论圣人体质、魔神权能与科学黑箱武装的大型魔幻战斗模组。每个魔法体系均拥有独立的创造模式标签页、专属 3D 建模灵装、差异化几何魔法阵渲染、独立成就进度树及 JEI 配方适配。

---

## ✨ 核心内容 / Key Features

1. **北欧魔法体系 (Norse Magic)**：7×7 世界树神殿祭坛、地脉魔力精炼、四大卢恩石板、全能神·托尔、女武神圣人·布伦希德、王室圣人·席微亚、欧雷尔斯（北欧王座/妖精化）、半步魔神、完美魔神·**主神之枪 (Gungnir)**（投掷撕裂时空、相位终焉、世界归还）。
2. **十字教体系 (Christianity)**：5×5 大圣堂仪式圣坛、魔道书原典·自动书记（John's Pen）、莲花杖、猎杀魔女之王、生命之水、天草式圣人·神裂火织（3D 七天七刀 & 唯闪）、神之右席三席与顶点 **右方之火（第三只手 / 妖精化 / 伯利恒之星）**。
3. **黄金黎明体系 (Golden Dawn)**：5×5 布莱斯路秘仪神殿、小秘仪塔罗、狄翁·弗琼黑盒子、黎明晨光·柏德威「剑与杯之杖」，以及 10°=1□ 双顶点 **马瑟斯（四象秘仪 & 布莱斯路秘宝）** 与 **亚雷斯塔（3D 冲击之杖 & 十倍宇宙大爆炸）**。
4. **蔷薇十字体系 (Rosicrucian — Creative Only)**：安娜·施普伦格尔、安娜·金斯福德（唱歌的圆盘）、CRC（3D 黄金蔷薇十字架 / 膨胀碳弹 / 假地狱）。
5. **希腊-罗马魔神 · 普洛塞庇娜 (Proserpina — Creative Only)**：灵装 **「冥河一炬」**，支持【春之女神】（免死、催熟、复原世界）与【冥河女神 · 神罚春逝】（60 格高空正二十面体、全图冰封、16 柱冰刺光束汇聚引爆）双形态。
6. **埃及神话魔神 · 奈芙蒂斯 (Nephthys — Creative Only)**：常驻准灵装 **「泣女裹布」**（包帯宇宙级防劣化、水の刃、涙の術式·伝播の涙含淋雨失效弱点、泣女终焉大潮）与 **「卡诺匹斯存在备份罐」**（99% 跨维度备份瞬移 & 1% 粒子化重构治愈）。
7. **科学黑箱 · A.A.A. 对魔术式驱动铠**：3D 重装机械翼胸甲、鞘翅式自由方向高速飞行与调速、电磁炮 / 全弹导弹 / 电磁彻甲钻头（半步魔神特攻）。

---

## 🛠️ 本地构建与一键更新版本号

### 环境要求
- JDK 17（Temurin 17）
- Minecraft `1.20.1` + Fabric Loader `>=0.15.0` + Fabric API
- 可选推荐：JEI（查看多方块祭坛配方）

### 一键更新版本号脚本
直接双击根目录的 `bump-version.bat`，或在 PowerShell 中运行：

```powershell
# 交互式输入新版本号
.\bump-version.ps1

# 或直接命令行指定版本号并自动提交推送到 GitHub
.\bump-version.ps1 -NewVersion 2.1.0 -GitPush
```

脚本会自动完成：
1. 更新 `gradle.properties` 中的 `mod_version`（`fabric.mod.json` 会自动同步 `${version}`）；
2. 调用 Gradle 编译生成 `build/libs/toaru-phases-magic-<版本号>.jar`；
3. 自动替换测试端 `mods` 目录中的旧版本 `.jar`（如存在）；
4. 可选自动 `git add / commit / tag v<版本号> / push` 到 GitHub。

---

## 📄 开源协议 / License
[MIT License](LICENSE)
