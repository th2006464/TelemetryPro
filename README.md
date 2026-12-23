<div align="center">

<img src="docs/logo.png" width="120" alt="Telemetry Pro" />

# 🛰️ Telemetry Pro

**离线 GPS 遥测监控 · Aviation Glass-Cockpit Instrument Cluster**

[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.21-7F52FF?logo=kotlin)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202023.10-4285F4?logo=jetpackcompose)](https://developer.android.com/compose)
[![Min SDK](https://img.shields.io/badge/Min%20SDK-26-4CAF50?logo=android)](https://developer.android.com)
[![License](https://img.shields.io/badge/License-MIT-blue)](LICENSE)

[中文](#中文) · [English](#english)

</div>

<p align="center">
  <img src="docs/screens.png" width="90%" alt="Telemetry Pro — Position, Map, Satellites, Tracks, Settings" />
</p>

---

<a name="中文"></a>

## 中文

纯本地、零网络的 Android GPS 遥测监控应用。将手机化身为航空级深空仪器 — 实时 GNSS 数据、多星座卫星追踪、离线城市地图、轨迹记录与回溯，以深空仪器暗色主题呈现（v1.11 起按 Apple HIG 规范重设计）。

### 功能（v1.11 · 五页架构）

#### 位置 Position
- **GNSS 坐标** — 大号等宽数字，DD/DMS 双格式，含定位来源与首次定位耗时 (TTFF)
- **运动面板** — 地面速度、高度、真实垂直速度（12s 高度差窗口 + EMA 平滑）、精度、卫星数
- **定位来源面板**（可折叠）— A-GNSS 辅助状态、网络连接、航向、基站诊断（运营商/制式/信号/小区标识）

#### 地图 Map — 离线飞行地图
- **点阵世界地图** — 720×360 墨卡托网格，完全离线渲染
- **最近大城市卡片** — 距离 + 八方位罗盘方向 + 地图虚线连线；另有次近城市角标
- **209 个中英双语城市**（三级分级：锚点城市常显，缩放后逐级展开）
- **经纬网格**（30° 经线 + 关键纬线，带标签）与当前航向箭头
- **录制轨迹叠加** — 飞机上即可知道自己在哪个城市附近

#### 卫星 Satellites
- **星座概览** — 每个星座的可见/参与定位数，按星座配色
- **SNR 柱状图** — 最强卫星信号强度，按星座着色
- **卫星清单** — SVID、星座、仰角、方位角、SNR、锁定状态
- **完善排序** — 信号/星座/编号/仰角 × 升降序，持久化记忆

#### 轨迹 Tracks
- **战术网格地图** — 录制（琥珀）/回溯（绿）/参考路径（虚线）/航点菱形/偏航红圈
- **航点标记** — 命名航点，回溯时显示下一航点距离与方向
- **回溯模式** — 正向/反向，启动前校验与轨迹端点距离，已走/剩余实时统计
- **历史管理** — 时间/距离/时长/名称排序，重命名，删除需二次确认
- **存储 v2** — JSON 文件原子写入，名称无字符限制，旧数据自动迁移

#### 设置 Settings
- **真实单位系统** — 速度（km/h / mph / kn）、高度（m / ft）、距离（km / mi）全局生效并持久化
- **坐标格式** — DD / DMS
- **NMEA 记录** — 随轨迹录制自动开关
- **网络辅助定位开关** 与语言切换
- **隐私** — 仅前台定位权限，所有数据仅存本机

#### 飞行模式检测
自动识别高速/高空环境：
- **速度 > 200 km/h** → `FLIGHT?` 指示器
- **高度 > 8,000 m** → `HIGH ALT` 指示器

### 八星座区分

每个 GNSS 系统在所有视图中均独立识别并以专属颜色标记：

| 星座 | 颜色 | 色值 |
|:---|:---|:---|
| **GPS**（美国） | 信号绿 | `#52D68F` |
| **GLONASS**（俄罗斯） | 天蓝 | `#6FB7FF` |
| **Galileo**（欧盟） | 薰衣草紫 | `#C79BEB` |
| **BeiDou / 北斗**（中国） | 琥珀橙 | `#FFB454` |
| **QZSS**（日本） | 青绿 | `#4FD1C5` |
| **IRNSS**（印度） | 玫瑰粉 | `#F58FB4` |
| **SBAS** | 中性灰 | `#9A9DA3` |
| **未知** | 暗灰 | `#63666B` |

通过 Android `GnssStatus.getConstellationType()`（API 26+）识别。

### 点阵世界地图

地图页内置一个完全由 Jetpack Compose `Canvas` 渲染的交互式世界地图 — 无需网络、无需瓦片服务器、无需 Google Maps。采用点阵网格 + 分级城市标签 + 最近大城市连线 + GPS 定位标记，并支持完整的双指缩放/单指拖动。

**渲染管线**（v1.8 升级网格，v1.11 重写渲染）：Natural Earth 50m 陆地多边形 → 720×360 墨卡托二值网格（0.5°/格）→ 离线 Base64 打包进源码 → 运行时预渲染 3× 超采样 `ImageBitmap`（每帧一次 `drawImage` GPU 调用）

```
┌──────────────────────────────────────────────────────────────────────┐
│  1. 生成脚本                 2. WorldMapGrid.kt     3. DotMatrixMap   │
│  ┌──────────────────┐      ┌──────────────────┐    ┌──────────────┐ │
│  │ tools/map/        │  →   │ 720×360 墨卡托   │ → │ 预渲染 3×    │ │
│  │ generate_world_   │      │ Base64 位图      │    │ ImageBitmap  │ │
│  │ map_v2.js         │      │ isLand(x,y):bool │    │ + 网格/城市/ │ │
│  │ (Natural Earth    │      │ (~0.5°/格)       │    │ 连线/轨迹    │ │
│  │  50m 多边形)      │      │                  │    │              │ │
│  └──────────────────┘      └──────────────────┘    └──────────────┘ │
└──────────────────────────────────────────────────────────────────────┘
```

#### 坐标系统

| 属性 | 值 |
|:---|:---|
| 网格尺寸 | 720 列 × 360 行（0.5°/格，约 55 km 精度） |
| 投影方式 | 墨卡托（Web Mercator 变体） |
| 纬度覆盖 | +85°N ~ −60°S（移除南极洲以提高有效区域密度） |
| X 轴 | −180° (第 0 列) → +180° (第 719 列)，线性映射 |
| Y 轴 | 墨卡托变换：`y = gridH × (1 − mercY(φ)/mercMax)`，行号由 `inverseMercatorLat` 反解 |
| 网格单元 | 正方形：通过固定宽高比保证 `cellW == cellH` |
| Canvas 适配 | 720:360 (2:1) letterbox — 短边填充留白，永不拉伸 |

Y 轴采用墨卡托投影来纠正等距矩形投影在极地附近的畸变。纬度被钳制在 ±85° 以避免极点的奇异性，然后通过逆 Gudermannian 函数映射：`yMerc = ln(tan(π/4 + φ/2))`。生成脚本对每一行使用 `inverseMercatorLat` 反解纬度后再做多边形填充，因此网格与运行时投影完全一致。

#### 固定宽高比与 Letterbox

无论可用 Canvas 空间如何变化，地图始终保持 720:360 (2:1) 的固定宽高比：

```
若 canvasAspect > worldAspect (宽屏)：
  → 按高度适配，水平 letterbox
  → mapH = canvasH × scale, mapW = mapH × 2.0

若 canvasAspect < worldAspect (竖屏)：
  → 按宽度适配，垂直 letterbox
  → mapW = canvasW × scale, mapH = mapW / 2.0

网格单元尺寸：
  cellW = mapW / 720, cellH = mapH / 360
  由于 mapW/mapH = 720/360 → cellW == cellH (正方形单元)
```

Letterbox 区域作为天然的视口边界 — 地图内容完美居中，多余空间以背景色填充。这是解决早期版本"地图变形"问题的根本方案。

#### GPS 定位标记

当获取到 GNSS 定位时，用户位置以琥珀色光点绘制在地图上（v1.11 视觉）：

- **光晕** — 11px 半径琥珀 Accent 低透明度
- **实心点** — 5.5px Accent
- **核心** — 背景色小点，形成"环形"仪表感
- **航向箭头** — 有速度且 bearing 有效时，绘制朝向机翼形箭头

位置从 WGS84 坐标通过墨卡托网格变换映射为 Canvas 像素坐标，与所有地图元素共用同一套投影算法。

#### 手势交互

```
┌────────────────────────────────────────────────────┐
│ detectTransformGestures()                           │
│                                                     │
│  输入: centroid(px), pan(dx,dy), zoom(factor)       │
│                                                     │
│  ┌─────────────┐    ┌──────────────────────┐        │
│  │ 单指拖动     │ →  │ offset += pan (平移)  │        │
│  │ pan          │    │ 纯偏移累加            │        │
│  └─────────────┘    └──────────────────────┘        │
│                                                     │
│  ┌─────────────┐    ┌──────────────────────┐        │
│  │ 双指捏合     │ →  │ 锚定缩放:             │        │
│  │ pinch        │    │                       │        │
│  │              │    │ actualZoom = newScale  │        │
│  │              │    │             / oldScale │        │
│  │              │    │                       │        │
│  │              │    │ offset = centroid      │        │
│  │              │    │   - newLeft            │        │
│  │              │    │   - actualZoom         │        │
│  │              │    │   × (centroid          │        │
│  │              │    │      - oldLeft         │        │
│  │              │    │      - offset)         │        │
│  └─────────────┘    └──────────────────────┘        │
│                                                     │
│  缩放范围: 0.6× – 24×                               │
└────────────────────────────────────────────────────┘
```

**锚定缩放**是关键细节：当 scale 改变时，`mapLeft`/`mapTop` 也会因 letterbox 区域变化而改变。公式补偿了这一偏移，使得双指中点在地图内容上保持静止。没有这个补偿，地图会在缩放时向屏幕左上角漂移 — 这个 bug 在 v1.6.0–v1.6.3 持续存在，最终在 v1.6.4 彻底修复。

#### 自动居中

首次绘制时，地图自动以 GPS 定位点为中心：

- **已有定位** → 居中于实际 `(纬度, 经度)`
- **尚未定位** → 回退居中于中国中心 (35°N, 105°E)
- `centeredOnFix` 标志确保每次定位获取仅执行一次居中 — 后续拖动完全由用户控制

#### 城市标签（209 个城市 · 三级分级）

城市标记以三个视觉层级呈现（v1.11 重做），配色为地图专用灰阶，随缩放逐级展开：

| 层级 | 数量 | 说明 | 标签可见条件 |
|:---|:---|:---|:---|
| Tier 1 锚点城市 | ~40 | 北京/上海/东京/伦敦/纽约/悉尼… | 任意缩放常显 |
| Tier 2 主要城市 | ~130 | 省会与大区中心 | 缩放 ≥ 1.7× |
| Tier 3 区域填充 | ~40 | 次级城市 | 缩放 ≥ 4× |

- 城市名**中英双语**，随应用语言切换（`City.displayName(isZh)`）
- **最近大城市**以 InfoBlue 虚线与当前位置连线，卡片同时显示距离与八方位
- 标签通过 Compose `TextMeasurer` 用 `drawText()` 渲染 — 每个标签无 `BasicText` 组合项开销
- 可见性由缩放阈值和 Canvas 边界双重控制（超出边距即剔除）

覆盖范围（节选）：

| 区域 | 数量 | 示例 |
|:---|:---|:---|
| 中国 | 35 | 北京、上海、重庆、武汉、成都、哈尔滨… |
| 东亚 | 6 | 东京、首尔、乌兰巴托… |
| 东南亚 | 11 | 曼谷、新加坡、雅加达、马尼拉、河内… |
| 南亚 | 9 | 德里、孟买、达卡、科伦坡、加德满都… |
| 中亚 | 5 | 塔什干、阿斯塔纳、比什凯克… |
| 俄罗斯 | 8 | 海参崴、新西伯利亚、伊尔库茨克、喀山… |
| 西亚/中东 | 15 | 迪拜、利雅得、德黑兰、巴格达、伊斯坦布尔… |
| 欧洲 | 40 | 伦敦、巴黎、柏林、莫斯科、罗马、马德里… |
| 非洲 | 29 | 开罗、拉各斯、内罗毕、开普敦、金夏沙、杜阿拉… |
| 北美洲 | 23 | 纽约、洛杉矶、西雅图、丹佛、多伦多、墨西哥城… |
| 南美洲 | 16 | 圣保罗、布宜诺斯艾利斯、利马、基多、拉巴斯… |
| 大洋洲 | 13 | 悉尼、墨尔本、奥克兰、达尔文、火奴鲁鲁… |

#### 录制轨迹叠加

录制轨迹时（轨迹页），路径以琥珀色（MapTrack）叠加在世界地图上 — 与陆地、城市、连线共用同一投影，飞行途中可回看整段航迹。

#### 数据文件

| 文件 | 作用 |
|:---|:---|
| `WorldMapGrid.kt` | 720×360 Base64 陆地位图：`isLand(col, row)` 高速网格查询（生成脚本产出，勿手改） |
| `WorldMapProjection.kt` | 墨卡托正反解（`longitudeToGridX` / `mercatorY` / `inverseMercatorLat`） |
| `WorldMapCities.kt` | 209 个中英双语城市坐标 + `nearestCities()` 就近查询 |
| `DotMatrixMap.kt` | Canvas 组件：3× 超采样位图、网格线、分级城市、连线、轨迹、手势 |

### 架构

```
┌────────────────────────────────────────────────┐
│                  Jetpack Compose UI              │
│  ┌─────┐ ┌─────┐ ┌─────┐ ┌─────┐ ┌─────┐     │
│  │位置 │ │地图 │ │卫星 │ │轨迹 │ │设置 │     │
│  └──┬──┘ └──┬──┘ └──┬──┘ └──┬──┘ └──┬──┘     │
│     └────────┴───────┴──────┴────────┘         │
│                       │                          │
│              GpsViewModel（共享）                 │
│              LocationState StateFlow              │
│         + 单位/排序偏好（持久化）                  │
├───────────────────────┼──────────────────────────┤
│               GpsRepository                      │
│  ┌────────────────┼──────────────────────┐       │
│  │        LocationManager (Android)      │       │
│  │  ┌────────┐ ┌────────┐ ┌─────────┐   │       │
│  │  │位置监听│ │GNSS回调│ │NMEA监听 │   │       │
│  │  │(1秒)  │ │(原始数据)│ │(原始语句)│  │       │
│  │  └────────┘ └────────┘ └─────────┘   │       │
│  └──────────────────────────────────────┘       │
├──────────────────────────────────────────────────┤
│        TrackRepository（JSON 持久化 v2）           │
├──────────────────────────────────────────────────┤
│                  Android GNSS 硬件层               │
└──────────────────────────────────────────────────┘
```

**MVVM + StateFlow** — 五个页面共享一个 `GpsViewModel`，统一的 `LocationState` 数据类供所有视图消费。`WhileSubscribed(5000)` 策略确保最后一个观察者离开后 GPS 仍运行 5 秒。

**零 Google Play Services** — 仅使用 `android.location.LocationManager`，可在 AOSP/非 Google 设备运行，完全无需网络。

**1 秒刷新周期** — 三路并行事件驱动数据流：`LocationListener`、`GnssStatus.Callback`、`NMEAListener`。

### 项目结构

```
TelemetryPro/
├── app/
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/telemetrypro/app/
│       │   ├── MainActivity.kt          # 入口，AppTab 五页导航宿主
│       │   ├── data/
│       │   │   ├── Constellation.kt     # 八星座枚举 + 颜色映射
│       │   │   ├── GpsRepository.kt     # LocationManager 封装 + VSI 计算
│       │   │   ├── LocationState.kt     # UI 状态数据类
│       │   │   ├── SatelliteInfo.kt     # 卫星 + 统计模型
│       │   │   ├── TrackSession.kt      # 轨迹/航点数据类
│       │   │   ├── TrackRepository.kt   # 轨迹存储 v2（JSON 原子写入）
│       │   │   ├── GeoUtils.kt          # Haversine/方位角/DMS 地理计算
│       │   │   └── Units.kt             # 单位枚举与换算
│       │   ├── viewmodel/
│       │   │   └── GpsViewModel.kt      # 共享 ViewModel + 偏好持久化
│       │   └── ui/
│       │       ├── theme/               # Deep-Space Instrument 设计令牌
│       │       ├── components/          # StatusHeader/DataCard/GridMap 等
│       │       ├── map/                 # 点阵世界地图
│       │       │   ├── DotMatrixMap.kt   # Canvas + 手势 + 投影 + 分级城市
│       │       │   ├── WorldMapCities.kt # 209 个中英双语城市
│       │       │   ├── WorldMapGrid.kt   # 720×360 Base64 陆地位图(生成)
│       │       │   └── WorldMapProjection.kt # 墨卡托正反解
│       │       └── screens/             # 位置/地图/卫星/轨迹/设置
│       └── res/
├── tools/map/generate_world_map_v2.js   # 地图位图生成脚本
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

### 设计系统 — Deep-Space Instrument（v1.11）

按 Apple HIG 视觉规范重做：暗色唯一主题（产品身份）、分层表面、单一强调色、等宽字体承载一切测量值。

| 角色 | 色值 | 用途 |
|:---|:---|:---|
| 背景 | `#0B0C0E` | 页面底色 |
| 表面 | `#141519` → `#1B1D22` → `#24262C` | 三层卡片（表面/高/最高），发丝线 `#2A2D33` 分隔 |
| 强调色（琥珀） | `#FFC94A` | 选中态、关键数值、地图定位点（OnAccent `#221A00`） |
| 成功绿 | `#52D68F` | 3D 定位、已锁定卫星、回溯轨迹 |
| 警告琥珀 | `#FFB454` | 搜索中、飞行提示 |
| 错误红 | `#FF5A5F` | 停止按钮、偏航警告、删除 |
| 信息蓝 | `#7DB1FF` | 城市连线、下降指示 |
| 文字 | `#EFEFF1` / `#A2A4AA` / `#7A7C83` | 主/次/三级 |

**字体**：系统 Monospace（数据数值 — 等宽防抖）+ 系统 Sans（标签、导航）；数据字阶 13/16/22/30/40sp，界面字阶 11–24sp。

**特效**：仅活动状态灯呼吸（1400ms），克制使用 — 仪表感来自版式与留白，不靠光效。

### 构建

```bash
git clone https://github.com/th2006464/TelemetryPro.git
cd TelemetryPro
./gradlew assembleDebug
```

| 组件 | 版本 |
|:---|:---|
| Kotlin | 1.9.21 |
| Compose BOM | 2023.10.01 |
| 最低 SDK | 26 (Android 8.0) |
| 目标 SDK | 34 |
| Gradle | 8.2 |

零第三方 UI/地图依赖 — 世界地图、网格地图、图表全部自绘 Canvas。

### 开发心得

1. **主题即代码** — Deep-Space Instrument 设计令牌 1:1 落在 `Color.kt`/`Type.kt`/`Shape.kt`，后续新增页面自动继承一致视觉。
2. **系统字体而非打包字体** — v1.11 起使用系统 Monospace/Sans：零体积成本、跟随系统无障碍设置，等宽特性由系统等宽字体保证。
3. **自绘点阵地图替代任何地图 SDK** — 无 Play Services、无瓦片、无网络；3× 超采样预渲染位图让拖动/缩放每帧只有一次 `drawImage` GPU 调用。
4. **GnssStatus.Callback 替代 GpsStatus.Listener** — 现代 API（24+）提供 `getConstellationType()` 实现八星座区分，并支持逐卫星 `hasAlmanacData()`/`hasEphemerisData()`。
5. **单一 ViewModel** — 五个页面共用同一个 GPS 数据源，生命周期由 `MainActivity` 统一管理，切换标签不重启 GNSS 引擎。
6. **速度噪声** — `Location.getSpeed()` 返回 m/s，低速时有抖动。当前展示原始读数；垂直速度已用 12s 滑动窗口 + EMA 平滑处理。
7. **纯 JDK 构建** — 无需 Android Studio。关键配置：`local.properties` 指向 SDK 根目录、`ANDROID_HOME` 环境变量、`gradle.properties` 设置 `android.useAndroidX=true`。
8. **点阵地图手势演进** — 地图手势经历了四轮迭代：v1.4.2 将地图从 ScrollView 中移出（解决事件被父组件拦截）；v1.6.1 尝试手动 `awaitPointerEventScope` 底层事件处理（因 `awaitEachGesture` 无 Compose 1.5.x 支持而放弃）；v1.6.2 实现 anchored zoom 但缺 `mapLeft` 补偿（放大时向左上角漂移）；v1.6.4 回归 `detectTransformGestures` 并补全 letterbox 偏移补偿，最终根治所有交互问题。
9. **负数取模陷阱** — Kotlin 的 `%` 运算符对负数返回负值（与 Python/数学定义不同），导致 v1.6.3 地图网格整整偏移 48 列。移除取模操作、直接使用原始偏移值是最简解决方案。

### 维护指南（给后续 AI / 开发者）

> 本章节是项目的「护身符」。TelemetryPro 经过 v1.4–v1.7 共 13 个版本的迭代，踩过许多 Compose / Android GNSS / 坐标投影的坑。下列内容记录了**哪些代码不能随意改动**、**常见问题的根因**、以及**维护时必须遵守的规则**。任何 AI 或人类在修改本项目前，请先通读本节。

#### 一、架构总览与分层职责

```
┌─────────────────────────────────────────────────────────────┐
│  UI 层 (ui/screens, ui/components, ui/map)                    │
│  - 纯 Compose，无 Android Framework 调用（除 Activity 引用）  │
│  - 通过 StateFlow 收集状态，事件回调上抛 ViewModel            │
│  - 严禁在 Composable 中直接调用 LocationManager              │
├─────────────────────────────────────────────────────────────┤
│  ViewModel 层 (viewmodel/GpsViewModel.kt)                    │
│  - 唯一的状态聚合点：combine(gpsState, recording, ...)        │
│  - SharingStarted.WhileSubscribed(5000) — 离开页面 5s 后停 GPS │
│  - 持有 SharedPreferences（在线模式开关持久化）                │
│  - 网络监控：registerDefaultNetworkCallback + checkNetworkImmediate │
├─────────────────────────────────────────────────────────────┤
│  Repository 层 (data/GpsRepository.kt)                       │
│  - 封装 LocationManager，三路监听并行：                       │
│    LocationListener(1s) + GnssStatus.Callback + NMEAListener │
│  - 卫星去重：按 (constellationType, svid) 去重，后覆盖前      │
│  - NaN 清洗：getCn0DbHz() 可能返回 NaN，必须过滤              │
│  - 无 Google Play Services 依赖（纯 AOSP API）                │
├─────────────────────────────────────────────────────────────┤
│  数据层 (data/*.kt)                                          │
│  - LocationState: 单一 UI 状态数据类，所有页面共用            │
│  - Constellation: 8 星座枚举，映射 Android GnssStatus 常量    │
│  - SatelliteInfo: 单卫星模型，lockStatus 为派生属性           │
│  - TrackRepository/TrackSession: 轨迹录制（Room 预留）        │
└─────────────────────────────────────────────────────────────┘
```

**关键设计原则**：
- **单一 ViewModel**：四个页面共用 `GpsViewModel`，生命周期绑定 `MainActivity`。切换 Tab 不重启 GNSS。
- **单一状态流**：`LocationState` 是唯一 UI 状态来源。新增字段直接加到 data class，UI 通过 `state.xxx` 读取。
- **零网络依赖**：除在线模式（AGPS 辅助）外，所有功能离线可用。地图完全自渲染，无瓦片下载。

#### 二、红线代码清单（严禁随意修改）

以下代码经过多轮调试才稳定工作，**修改前必须充分理解其历史背景**：

| 文件 / 位置 | 代码 | 为什么不能动 |
|:---|:---|:---|
| `DotMatrixMap.kt` 锚定缩放公式 | `offsetX = centroid.x - newLeft - actualZoom * (centroid.x - oldLeft - offsetX)` | 缺少 `newLeft`/`oldLeft` 补偿会导致缩放时地图向左上角漂移（v1.6.2 bug）。`mapLeft` 随 scale 变化，必须用 old/new 两套值计算。 |
| `DotMatrixMap.kt` `gridStartX` | `val gridStartX = mapLeft + offsetX`（**无取模**） | v1.6.3 曾用 `% cellW` 导致负数取模 bug，地图偏移 48 列。Kotlin `%` 对负数返回负值，与 Python 不同。**永远不要加回取模**。 |
| `DotMatrixMap.kt` `latLngToCanvas` | `gridStartX + gx * cellW`（**无 +cellW/2**） | v1.7.1 移除了多余的半格偏移。`gx` 已是连续坐标，加半格会导致城市标签与陆地点阵错位，全屏模式尤其明显。 |
| `DotMatrixMap.kt` `centeredOnFix` 标志 | 首次 fix 时居中一次，之后用户控制 | 若每次 fix 都重置 offset，用户拖动后会被瞬间拉回。`centeredOnFix` 确保"居中仅一次"语义。 |
| `DotMatrixMap.kt` 固定宽高比 | `worldAspect = 720f / 360f` + letterbox | 横屏全屏时若按 Canvas 实际宽高拉伸，地图会变形。固定 2:1 + letterbox 是唯一正确方案。 |
| `GpsRepository.kt` 卫星去重 | `satMap[constellationType to svid] = info` | 部分设备同一卫星会以 UNKNOWN + 真实星座双重上报，不去重会导致 LazyColumn key 冲突崩溃（v1.6.4 闪退根因）。 |
| `SatellitesScreen.kt` LazyColumn key | `key = { "${it.constellation.constellationType}_${it.svid}" }` | 必须用 `constellationType`（Int）而非 `label`（String），因为 UNKNOWN 星座下 svid 跨系统重叠。**不能用 label + svid**。 |
| `GpsViewModel.kt` 网络监控 | `registerDefaultNetworkCallback` + `checkNetworkImmediate()` | v1.6.2 曾用 `registerNetworkCallback(NetworkRequest)`，部分设备回调不触发。`registerDefaultNetworkCallback` 更可靠，配合主动查询避免竞态。 |
| `GpsRepository.kt` NaN 清洗 | `status.getCn0DbHz(i).let { if (it.isNaN() \|\| it < 0) 0f else it }` | `getCn0DbHz` 在卫星无信号时返回 NaN，`coerceIn` 对 NaN 无效，会导致 SNR 柱状图和 avgSnr 计算异常。 |
| `WorldMapGrid.kt` Base64 位图 | `bitmap: ByteArray` + `isLand(x, y)` | 这是离线预生成的 720×360 陆地位图，**不要手动编辑字节**。如需更新海岸线，运行 `tools/map/generate_world_map_v2.js` 重新生成（历史教训：v1.6.x 曾手改 RLE 导致海岸线错位）。 |
| ~~`FullscreenMapScreen.kt` 横屏~~ | 已于 v1.11 移除 | 全屏地图模式随信息架构重组（五页制）移除；地图页本身即全幅。 |

#### 三、常见问题与排查思路

**1. 地图无法拖动 / 缩放漂移**
- 检查 `DotMatrixMap` 是否被嵌套在 `ScrollView`/`Column` 内且未加 `.clipToBounds()` — 父组件会拦截触摸事件
- 检查 `detectTransformGestures` 是否被替换为手动 `awaitPointerEventScope` — Compose 1.5.x 中后者极易出错，**坚持用原生 API**
- 检查 anchored zoom 公式是否包含 `oldLeft`/`newLeft` — 缺失会导致缩放向左上角漂移

**2. 进入卫星页闪退**
- 根因 99% 是 LazyColumn key 不唯一。检查 `GpsRepository.updateSatelliteData()` 是否做了 `(constellationType, svid)` 去重
- 检查 `SatellitesScreen` 的 `items(key = ...)` 是否用了 `constellationType`（Int）而非 `label`（String）
- 检查 SNR 是否有 NaN — `coerceIn` 对 NaN 无效，需先 `isNaN()` 判断

**3. 在线模式切换后显示"等待网络"**
- `registerDefaultNetworkCallback` 必须配合 `checkNetworkImmediate()` 主动查询
- `setOnlineMode()` 中必须调用 `repository.restart()` 重启 GPS 监听
- 切换时立即调用 `checkNetworkImmediate()` 刷新状态，不等回调

**4. 地图变形 / 城市标签错位**
- 检查 `gridStartX` 是否被加了 `% cellW` — 移除它
- 检查 `latLngToCanvas` 是否被加了 `+ cellW/2` — 移除它
- 检查 `mapW`/`mapH` 计算是否遵循固定 720:360 宽高比 — 不能用 Canvas 实际宽高直接拉伸

**5. 构建失败：找不到 Java / SDK**
- `JAVA_HOME` 必须指向 JDK 17（项目路径：`C:/Users/Fox/.workbuddy/android-tools/jdk-17.0.19+10`）
- `local.properties` 中 `sdk.dir` 必须指向 Android SDK 根目录
- Gradle 8.2 + Kotlin 1.9.21 + Compose BOM 2023.10.01 是验证过的组合，**不要随意升级**

**6. GitHub Release 中文乱码**
- PowerShell heredoc 中的 curl `--data-binary` 会破坏 UTF-8 编码
- 解决：将 JSON 写入独立 `.json` 文件，用 `curl -d @file.json` 读取

#### 四、维护流程规则

1. **改前先读**：修改任何文件前，先读全文理解上下文，不要凭函数名猜测
2. **小步提交**：每次只改一个功能点，立即构建验证，再继续下一个
3. **保留注释**：代码中的 `// 关键` / `// 不要修改` 注释是历史教训，保留它们
4. **版本号递增**：每次发布 `versionCode + 1`，`versionName` 按语义化版本
5. **APK 命名**：`TelemetryPro_v{versionName}.apk`，通过 `build.gradle.kts` 的 `outputFileName` 配置
6. **构建命令**：
   ```bash
   export JAVA_HOME="C:/Users/Fox/.workbuddy/android-tools/jdk-17.0.19+10"
   cd D:/workbuddy/gps/TelemetryPro
   ./gradlew assembleDebug
   ```
7. **发布流程**：commit → push main → 创建 tag → GitHub API 创建 Release → 上传 APK
8. **测试要点**：室内（无 fix）+ 室外（有 fix）+ 地图页缩放平移 + 卫星页有卫星时进入

#### 五、给 AI 维护者的特别指引

> 如果你是接手本项目的 AI 助手，请特别注意：

1. **不要"优化"地图手势代码**。`detectTransformGestures` + anchored zoom 公式是四轮迭代后的最终方案。任何"简化"都会引入 bug。
2. **不要给 `latLngToCanvas` 加半格偏移**。`gx` 是连续浮点坐标，不需要 `+ cellW/2`。加了会导致城市标签与陆地点阵错位。
3. **不要给 `gridStartX` 加取模**。Kotlin `%` 对负数返回负值，会破坏网格定位。
4. **不要把 LazyColumn key 改成 `label + svid`**。UNKNOWN 星座下 svid 跨系统重叠，必须用 `constellationType`（Int）。
5. **不要用 `registerNetworkCallback(NetworkRequest)`**。部分设备回调不触发，必须用 `registerDefaultNetworkCallback`。
6. **不要移除 NaN 检查**。`getCn0DbHz()` 和 `coerceIn()` 对 NaN 的行为不符合直觉。
7. **不要把地图放进 ScrollView**。父组件会拦截单指拖动事件。
8. **不要升级 Gradle / Kotlin / Compose 版本**除非充分测试。当前组合是验证过的稳定版本。
9. **修改前先读 `D:/workbuddy/gps/.workbuddy/memory/` 下的日志**，了解历史决策和踩坑记录。
10. **构建后必须实际安装测试**，不要假设编译通过就等于功能正确。地图手势、卫星页闪退、网络状态这些问题只在运行时暴露。

#### 六、数据流详解

```
Android GNSS HAL
      │
      ▼
LocationManager
      │
      ├── LocationListener (1s 间隔)
      │     └── onLocationChanged → updateLocationData()
      │           └── 更新 latitude/longitude/speed/altitude → _locationState
      │
      ├── GnssStatus.Callback
      │     └── onSatelliteStatusChanged → updateSatelliteData()
      │           └── 去重 + NaN 清洗 + 分组统计 → _locationState.satellites
      │
      └── NMEAListener
            └── onNmeaMessage → _nmeaBuffer (仅当 nmeaLoggingEnabled)
                  └── 滚动缓冲区 (max 30 行) → _locationState.nmeaLogLines

GpsViewModel
      │
      ├── combine(locationState, isRecording, distanceKm, trackPoints)
      │     └── → state: StateFlow<LocationState>  (UI 唯一数据源)
      │
      ├── observeGpsForTracking()
      │     └── locationState.collect → trackRepository.appendPoint() (录制中)
      │
      └── monitorNetwork()
            └── registerDefaultNetworkCallback + checkNetworkImmediate
                  └── → isNetworkAvailable: StateFlow<Boolean>

UI Screens
      └── collectAsState() → Compose 重组 → Canvas 渲染
```

**状态更新频率**：LocationListener 每 1 秒触发，GnssStatus 每次卫星状态变化触发（通常 1–4 秒）。UI 重组由 StateFlow 驱动，无需手动 invalidate。

### 权限

```xml
ACCESS_FINE_LOCATION   -- GNSS 精确定位
ACCESS_COARSE_LOCATION -- 网络定位（备用）
ACCESS_NETWORK_STATE   -- 网络可用性检测（在线模式状态显示）
```

v1.11 起不再申请 `ACCESS_BACKGROUND_LOCATION` 与 `INTERNET` — 纯前台定位、零网络传输。

### 许可证

MIT — 详见 [LICENSE](LICENSE)。

---

<a name="english"></a>

## English

Pure-local, network-free Android app that turns your device into a deep-space instrument cluster. Real-time GNSS data, multi-constellation satellite tracking, an offline city-level world map, track recording and backtrack — redesigned against Apple HIG lenses as of v1.11.

### Features (v1.11 · five tabs)

#### Position
- **GNSS coordinates** — large monospace figures, DD/DMS formats, fix source + time-to-first-fix
- **Motion panel** — ground speed, altitude, real vertical speed (12 s altitude window + EMA smoothing), accuracy, satellite count
- **Fix source panel** (collapsible) — A-GNSS assist state, connectivity, heading, cell diagnostics (operator / network type / signal / cell identity)

#### Map — offline flight map
- **Dot-matrix world map** — 720×360 Mercator grid, rendered fully offline
- **Nearest major city card** — distance + 8-wind bearing + dashed tie-line on the map; runner-up city chips
- **209 bilingual cities** (three tiers; anchor cities always labelled, more appear as you zoom)
- **Graticule** (30° meridians + key parallels, labelled) and heading arrow at the fix
- **Live track overlay** — see which city you're near, mid-flight

#### Satellites
- **Constellation overview** — visible/in-fix counts per system, constellation-coloured
- **SNR bar graph** — strongest satellites, colour-coded
- **Inventory** — SVID, constellation, EL/AZ, SNR, lock status
- **Full sorting** — signal / constellation / PRN / elevation × asc/desc, persisted

#### Tracks
- **Tactical grid map** — recording (amber) / backtrack (green) / reference path (dashed) / waypoint diamonds / off-path ring
- **Named waypoints** — next-waypoint distance & direction while backtracking
- **Backtrack mode** — forward/reverse with endpoint-distance check before start; walked/remaining stats
- **History** — sort by time/distance/duration/name, rename, delete with confirmation
- **Storage v2** — atomic JSON file, unrestricted names, legacy data auto-migrated

#### Settings
- **Real unit system** — speed (km/h / mph / kn), altitude (m / ft), distance (km / mi), applied app-wide and persisted
- **Coordinate format** — DD / DMS
- **NMEA logging** — toggles automatically with track recording
- **Network-assisted fix switch** and language
- **Privacy** — foreground location only; all data stays on device

#### Flight Mode Detection
Automatically detects high-speed/high-altitude environments:
- **Speed > 200 km/h** → `FLIGHT?` indicator
- **Altitude > 8,000 m** → `HIGH ALT` indicator

### 8-Constellation Differentiation

Each GNSS system is identified and colour-coded in every view:

| Constellation | Colour | Hex |
|:---|:---|:---|
| **GPS** (USA) | Signal Green | `#52D68F` |
| **GLONASS** (Russia) | Sky Blue | `#6FB7FF` |
| **Galileo** (EU) | Lavender Purple | `#C79BEB` |
| **BeiDou** (China) | Amber Orange | `#FFB454` |
| **QZSS** (Japan) | Teal | `#4FD1C5` |
| **IRNSS** (India) | Rose Pink | `#F58FB4` |
| **SBAS** | Neutral Grey | `#9A9DA3` |
| **Unknown** | Dark Grey | `#63666B` |

Identified via Android `GnssStatus.getConstellationType()` (API 26+).

### Dot-Matrix World Map

The Map tab features an embedded interactive world map rendered entirely in a Jetpack Compose `Canvas` — no network, no tile servers, no Google Maps. The map uses a dot-matrix grid with tiered city labels, a nearest-city tie-line, GPS position marker, and full pinch-zoom/pan gesture support.

**Pipeline** (grid upgraded in v1.8, renderer rewritten in v1.11): Natural Earth 50m land polygons → 720×360 Mercator binary grid (0.5°/cell) → Base64-packed into source → runtime pre-rendered 3×-supersampled `ImageBitmap` (one `drawImage` GPU call per frame)

```
┌──────────────────────────────────────────────────────────────────────┐
│  1. Generator script          2. WorldMapGrid.kt     3. DotMatrixMap │
│  ┌──────────────────┐      ┌──────────────────┐    ┌──────────────┐ │
│  │ tools/map/        │  →   │ 720×360 Mercator │ → │ Pre-rendered │ │
│  │ generate_world_   │      │ Base64 bitmap    │    │ 3× ImageBit- │ │
│  │ map_v2.js         │      │ isLand(x,y): bool│    │ map + grati- │ │
│  │ (Natural Earth    │      │ (~0.5°/cell)     │    │ cule/cities/│ │
│  │  50m polygons)    │      │                  │    │ tie-line    │ │
│  └──────────────────┘      └──────────────────┘    └──────────────┘ │
└──────────────────────────────────────────────────────────────────────┘
```

#### Coordinate System

| Property | Value |
|:---|:---|
| Grid dimensions | 720 columns × 360 rows (0.5°/cell, ~55 km precision) |
| Projection | Mercator (Web-Mercator variant) |
| Latitude span | +85°N to −60°S (Antarctica removed to increase density) |
| X-axis | −180° (col 0) → +180° (col 719), linear |
| Y-axis | Mercator transform; row latitudes derived via `inverseMercatorLat` in the generator |
| Cell shape | Square: `cellW == cellH` guaranteed by fixed aspect ratio |
| Canvas fit | 720:360 letterbox — pad shorter axis, never stretch |

The Y-axis uses a Mercator projection to correct polar distortion inherent in equirectangular maps. Latitudes are clamped to ±85° to prevent the singularities at the poles, then mapped through the inverse Gudermannian function: `yMerc = ln(tan(π/4 + φ/2))`. The generator fills polygons per-row using `inverseMercatorLat`, so the grid and the runtime projection agree exactly.

#### Fixed Aspect Ratio & Letterbox

The map enforces a strict 720:360 (2:1) aspect ratio regardless of the available canvas space:

```
If canvasAspect > worldAspect (wide screen):
  → Fit to canvas height, letterbox horizontally
  → mapH = canvasH × scale, mapW = mapH × 2.0

If canvasAspect < worldAspect (tall screen):
  → Fit to canvas width, letterbox vertically
  → mapW = canvasW × scale, mapH = mapW / 2.0

Grid cell size:
  cellW = mapW / 720, cellH = mapH / 360
  Since mapW/mapH = 720/360 → cellW == cellH (square cells)
```

The letterbox region acts as a natural viewport — the map content is perfectly centered, with extra space rendered as the background color. This is the root fix for the "map distortion" issue that plagued earlier versions.

#### GPS Position Marker

When a GNSS fix is acquired, the user's position is drawn as an amber instrument dot (v1.11 visual language):

- **Halo** — 11px radius, amber Accent at low alpha
- **Solid dot** — 5.5px Accent
- **Core** — small background-coloured punch-out for a ring look
- **Heading arrow** — wing-shaped arrow when speed and bearing are valid

Position is mapped from WGS84 coordinates to canvas pixel coordinates through the same Mercator grid transform used for all map elements.

#### Gesture Interaction

```
┌────────────────────────────────────────────────────┐
│ detectTransformGestures()                           │
│                                                     │
│  Input: centroid(px), pan(dx,dy), zoom(factor)      │
│                                                     │
│  ┌─────────────┐    ┌──────────────────────┐        │
│  │ Single finger│ →  │ offset += pan (drag)  │        │
│  │ pan          │    │ clamp pan only        │        │
│  └─────────────┘    └──────────────────────┘        │
│                                                     │
│  ┌─────────────┐    ┌──────────────────────┐        │
│  │ Two-finger   │ →  │ Anchored zoom:        │        │
│  │ pinch        │    │                       │        │
│  │              │    │ actualZoom = newScale  │        │
│  │              │    │             / oldScale │        │
│  │              │    │                       │        │
│  │              │    │ offset = centroid      │        │
│  │              │    │   - newLeft            │        │
│  │              │    │   - actualZoom         │        │
│  │              │    │   × (centroid          │        │
│  │              │    │      - oldLeft         │        │
│  │              │    │      - offset)         │        │
│  └─────────────┘    └──────────────────────┘        │
│                                                     │
│  Scale range: 0.6× – 24×                           │
└────────────────────────────────────────────────────┘
```

**Anchored zoom** is the critical detail: when the scale changes, `mapLeft`/`mapTop` also change because the letterbox region shifts. The formula compensates for this shift, keeping the pinch centroid stationary relative to the map content. Without this compensation, the map would "drift" toward the top-left corner during zoom — a bug that persisted across v1.6.0–v1.6.3 and was finally resolved in v1.6.4.

#### Auto-Centering

On first draw, the map centers on the user's GPS position:
- **Has fix** → center on actual `(latitude, longitude)`
- **No fix** → fallback to China center (35°N, 105°E)
- The `centeredOnFix` flag ensures centering executes exactly once per fix acquisition — subsequent pans are user-controlled

#### City Labels (209 Cities · Three Tiers)

City markers appear in three visual tiers (redone in v1.11), drawn in map-specific greys and expanding with zoom:

| Tier | Count | Description | Label visible |
|:---|:---|:---|:---|
| Tier 1 anchors | ~40 | Beijing/Shanghai/Tokyo/London/NYC/Sydney… | Always |
| Tier 2 major | ~130 | Provincial & regional capitals | Scale ≥ 1.7× |
| Tier 3 fill | ~40 | Secondary cities | Scale ≥ 4× |

- City names are **bilingual (Chinese/English)** and follow the app language (`City.displayName(isZh)`)
- The **nearest major city** gets an InfoBlue dashed tie-line to the current position; the card shows distance + 8-wind bearing
- Labels are rendered with `drawText()` using the Compose `TextMeasurer` — no `BasicText` composable overhead per label
- Visibility is gated by both scale threshold and canvas bounds (culled outside the margin)

Coverage by region:

| Region | Count | Examples |
|:---|:---|:---|
| China | 35 | Beijing, Shanghai, Chongqing, Wuhan, Chengdu, Harbin… |
| East Asia | 6 | Tokyo, Seoul, Ulaanbaatar… |
| Southeast Asia | 11 | Bangkok, Singapore, Jakarta, Manila, Hanoi… |
| South Asia | 9 | Delhi, Mumbai, Dhaka, Colombo, Kathmandu… |
| Central Asia | 5 | Tashkent, Astana, Bishkek… |
| Russia | 8 | Vladivostok, Novosibirsk, Irkutsk, Kazan… |
| West Asia / Middle East | 15 | Dubai, Riyadh, Tehran, Baghdad, Istanbul… |
| Europe | 40 | London, Paris, Berlin, Moscow, Rome, Madrid… |
| Africa | 29 | Cairo, Lagos, Nairobi, Cape Town, Kinshasa, Douala… |
| North America | 23 | New York, Los Angeles, Seattle, Denver, Toronto, Mexico City… |
| South America | 16 | São Paulo, Buenos Aires, Lima, Quito, La Paz… |
| Oceania | 13 | Sydney, Melbourne, Auckland, Darwin, Honolulu… |

#### Recorded Track Overlay

While recording (Tracks tab), the path overlays the world map in amber (MapTrack) — sharing the same projection as land, cities and the tie-line, so a whole flight can be reviewed mid-air.

#### Data Files

| File | Role |
|:---|:---|
| `WorldMapGrid.kt` | 720×360 Base64 land bitmap: `isLand(col, row)` fast lookup (generated — do not hand-edit) |
| `WorldMapProjection.kt` | Mercator forward/inverse (`longitudeToGridX` / `mercatorY` / `inverseMercatorLat`) |
| `WorldMapCities.kt` | 209 bilingual city coordinates + `nearestCities()` query |
| `DotMatrixMap.kt` | Canvas composable: 3×-supersampled bitmap, graticule, tiered cities, tie-line, track, gestures |

### Architecture

```
┌─────────────────────────────────────────────────────┐
│                   Jetpack Compose UI                  │
│  ┌────────┐ ┌────────┐ ┌────────┐ ┌────────┐ ┌────────┐ │
│  │Position│ │  Map   │ │ Satell.│ │ Tracks │ │Settings│ │
│  └───┬────┘ └───┬────┘ └───┬────┘ └───┬────┘ └───┬────┘ │
│      └──────────┴──────────┴─────────┴──────────┘       │
│                         │                            │
│              GpsViewModel (shared)                    │
│              LocationState StateFlow                  │
│         + unit/sort prefs (persisted)                 │
├──────────────────────┼──────────────────────────────┤
│               GpsRepository                          │
│  ┌──────────────────┼──────────────────────────┐    │
│  │         LocationManager (Android)           │    │
│  │  ┌──────────┐ ┌──────────┐ ┌────────────┐  │    │
│  │  │Location  │ │GnssStatus│ │  NMEA      │  │    │
│  │  │Listener  │ │Callback  │ │  Listener  │  │    │
│  │  │(1s ticks)│ │(raw GNSS)│ │(sentences) │  │    │
│  │  └──────────┘ └──────────┘ └────────────┘  │    │
│  └────────────────────────────────────────────┘    │
├──────────────────────────────────────────────────────┤
│        TrackRepository (JSON persistence v2)         │
├──────────────────────────────────────────────────────┤
│                  Android GNSS HAL                     │
└──────────────────────────────────────────────────────┘
```

**MVVM + StateFlow** — Single `GpsViewModel` shared across all five tabs. `LocationState` data class consumed by every view. `WhileSubscribed(5000)` keeps GPS alive for 5s after last observer disappears.

**No Google Play Services** — Uses only `android.location.LocationManager`. Works on AOSP/non-Google devices, zero network dependency.

**1-Second Refresh** — Three parallel event-driven streams: `LocationListener`, `GnssStatus.Callback`, `NMEAListener`.

### Project Structure

```
TelemetryPro/
├── app/
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/telemetrypro/app/
│       │   ├── MainActivity.kt          # Entry point, nav host
│       │   ├── data/
│       │   │   ├── Constellation.kt     # 8-system enum + colour map
│       │   │   ├── GpsRepository.kt     # LocationManager wrapper + VSI
│       │   │   ├── LocationState.kt     # UI state data class
│       │   │   ├── SatelliteInfo.kt     # Satellite + stats models
│       │   │   ├── TrackSession.kt      # Track/waypoint models
│       │   │   ├── TrackRepository.kt   # Track store v2 (atomic JSON)
│       │   │   ├── GeoUtils.kt          # Haversine/bearing/DMS helpers
│       │   │   └── Units.kt             # Unit enums + conversions
│       │   ├── viewmodel/
│       │   │   └── GpsViewModel.kt      # Shared ViewModel + prefs
│       │   └── ui/
│       │       ├── theme/               # Deep-Space Instrument design tokens
│       │       ├── components/          # Reusable widgets
│       │       ├── map/                 # Dot-matrix world map
│       │       │   ├── DotMatrixMap.kt   # Canvas + gestures + tiered cities
│       │       │   ├── WorldMapCities.kt # 209 bilingual cities
│       │       │   ├── WorldMapGrid.kt   # 720×360 Base64 land bitmap (generated)
│       │       │   └── WorldMapProjection.kt # Mercator forward/inverse
│       │       └── screens/             # Position/Map/Satellites/Tracks/Settings
│       └── res/
├── tools/map/generate_world_map_v2.js   # map bitmap generator
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

### Design System — Deep-Space Instrument (v1.11)

Redesigned against Apple HIG lenses: dark-only identity, layered surfaces, a single accent, monospace for every measurement.

| Role | Colour | Usage |
|:---|:---|:---|
| Background | `#0B0C0E` | Page base |
| Surfaces | `#141519` → `#1B1D22` → `#24262C` | Three card layers, hairline `#2A2D33` |
| Accent (Amber) | `#FFC94A` | Selection, key values, map fix dot (OnAccent `#221A00`) |
| Success Green | `#52D68F` | 3D fix, locked satellites, backtrack trail |
| Warning Amber | `#FFB454` | Searching, flight hints |
| Error Red | `#FF5A5F` | Stop buttons, off-path, delete |
| Info Blue | `#7DB1FF` | City tie-line, descent |
| Text | `#EFEFF1` / `#A2A4AA` / `#7A7C83` | Primary / secondary / tertiary |

**Fonts**: system Monospace (data values — anti-jitter) + system Sans (labels, navigation); data scale 13/16/22/30/40sp, chrome 11–24sp.

**Effects**: only the active status pip breathes (1400 ms) — restraint is the point; the instrument feel comes from typography and whitespace, not glow.

### Build

```bash
git clone https://github.com/th2006464/TelemetryPro.git
cd TelemetryPro
./gradlew assembleDebug
```

| Component | Version |
|:---|:---|
| Kotlin | 1.9.21 |
| Compose BOM | 2023.10.01 |
| Min SDK | 26 (Android 8.0) |
| Target SDK | 34 |
| Gradle | 8.2 |

Zero third-party UI/map dependencies — world map, grid map and charts are all hand-drawn Canvas.

### Development Notes

1. **Theme as Code** — Deep-Space Instrument tokens live 1:1 in `Color.kt`, `Type.kt`, `Shape.kt`. Every new screen automatically inherits the visual language.
2. **System fonts over bundled fonts** — v1.11 switched to system Monospace/Sans: zero APK cost, follows system accessibility settings, monospacing guaranteed by the platform.
3. **Hand-drawn dot map instead of any map SDK** — no Play Services, no tiles, no network; the 3×-supersampled pre-rendered bitmap keeps pan/zoom at one `drawImage` GPU call per frame.
4. **GnssStatus.Callback over GpsStatus.Listener** — Modern API (24+) enables `getConstellationType()` for 8-system differentiation, plus `hasAlmanacData()`/`hasEphemerisData()` per satellite.
5. **Single ViewModel** — Five tabs share one GPS data source; lifecycle managed in `MainActivity` not per-screen. Tab switching doesn't restart the GNSS engine.
6. **Speed Noise** — `Location.getSpeed()` returns m/s with low-velocity jitter. Raw readings displayed; vertical speed is already smoothed via a 12 s window + EMA.
7. **Build on Bare JDK** — No Android Studio required. Key: `local.properties` → SDK root, `ANDROID_HOME` env, `gradle.properties` → `android.useAndroidX=true`.
8. **Dot-Matrix Map Gesture Evolution** — The map gesture system evolved through 4 iterations: v1.4.2 removed the map from a ScrollView (to stop the parent intercepting touch events); v1.6.1 attempted manual `awaitPointerEventScope` low-level handling (abandoned — `awaitEachGesture` unavailable in Compose 1.5.x); v1.6.2 implemented anchored zoom but missed `mapLeft` compensation (causing top-left drift); v1.6.4 returned to `detectTransformGestures` and added full letterbox offset compensation, resolving all interaction bugs.
9. **Negative Modulo Gotcha** — Kotlin's `%` operator returns negative values for negative operands (unlike Python/math). This caused the map grid to shift by exactly 48 columns in v1.6.3. Removing the modulo entirely and using raw offset values was the simplest fix.

### Maintenance Guide (for AI / Developers)

> This section is the project's "guardian". TelemetryPro has been iterated through 13 versions (v1.4–v1.7), navigating many pitfalls in Compose, Android GNSS, and coordinate projection. The following records **which code must not be touched**, **root causes of common issues**, and **rules to follow during maintenance**. Any AI or human modifying this project must read this section first.

#### 1. Architecture Overview & Layer Responsibilities

```
┌─────────────────────────────────────────────────────────────┐
│  UI Layer (ui/screens, ui/components, ui/map)                │
│  - Pure Compose, no Android Framework calls (except Activity)│
│  - Collects state via StateFlow, events bubble up to ViewModel│
│  - NEVER call LocationManager directly in a Composable       │
├─────────────────────────────────────────────────────────────┤
│  ViewModel Layer (viewmodel/GpsViewModel.kt)                │
│  - Single state aggregation point: combine(gps, track, ...)  │
│  - SharingStarted.WhileSubscribed(5000) — GPS stops 5s after │
│    last observer leaves                                      │
│  - Holds SharedPreferences (online mode persistence)         │
│  - Network: registerDefaultNetworkCallback + checkImmediate   │
├─────────────────────────────────────────────────────────────┤
│  Repository Layer (data/GpsRepository.kt)                   │
│  - Wraps LocationManager, three parallel listeners:          │
│    LocationListener(1s) + GnssStatus.Callback + NMEAListener │
│  - Satellite dedup: by (constellationType, svid), last wins  │
│  - NaN sanitization: getCn0DbHz() may return NaN, must filter│
│  - No Google Play Services dependency (pure AOSP API)        │
├─────────────────────────────────────────────────────────────┤
│  Data Layer (data/*.kt)                                     │
│  - LocationState: single UI state class, shared by all screens│
│  - Constellation: 8-system enum, maps Android GnssStatus     │
│  - SatelliteInfo: per-sat model, lockStatus is derived       │
│  - TrackRepository/TrackSession: track recording (Room TBD)  │
└─────────────────────────────────────────────────────────────┘
```

**Key Design Principles**:
- **Single ViewModel**: All five screens share `GpsViewModel`, lifecycle bound to `MainActivity`. Tab switches don't restart GNSS.
- **Single State Flow**: `LocationState` is the only UI state source. Add fields directly to the data class; UI reads via `state.xxx`.
- **Zero Network Dependency**: Except online mode (AGPS assist), all features work offline. Map is fully self-rendered, no tile downloads.

#### 2. Red-Line Code (Do NOT Modify Without Full Context)

The following code took multiple debug iterations to stabilize. **Understand the history before touching**:

| File / Location | Code | Why It Must Not Change |
|:---|:---|:---|
| `DotMatrixMap.kt` anchored zoom | `offsetX = centroid.x - newLeft - actualZoom * (centroid.x - oldLeft - offsetX)` | Missing `newLeft`/`oldLeft` compensation causes top-left drift during zoom (v1.6.2 bug). `mapLeft` changes with scale; must use old/new pairs. |
| `DotMatrixMap.kt` `gridStartX` | `val gridStartX = mapLeft + offsetX` (**no modulo**) | v1.6.3 used `% cellW` causing negative-modulo bug, shifting grid 48 columns. Kotlin `%` returns negative for negative operands, unlike Python. **Never add modulo back**. |
| `DotMatrixMap.kt` `latLngToCanvas` | `gridStartX + gx * cellW` (**no +cellW/2**) | v1.7.1 removed the extra half-cell offset. `gx` is a continuous coordinate; adding half a cell misaligns city labels with land dots, especially in fullscreen. |
| `DotMatrixMap.kt` `centeredOnFix` | Centers once on first fix, then user-controlled | If offset resets on every fix, user pans get instantly overridden. `centeredOnFix` ensures "center exactly once" semantics. |
| `DotMatrixMap.kt` fixed aspect | `worldAspect = 720f / 360f` + letterbox | If stretched to actual canvas dimensions in landscape fullscreen, the map distorts. Fixed 2:1 + letterbox is the only correct approach. |
| `GpsRepository.kt` satellite dedup | `satMap[constellationType to svid] = info` | Some devices report the same satellite as UNKNOWN + real constellation. Without dedup, LazyColumn key collision crashes (v1.6.4 crash root cause). |
| `SatellitesScreen.kt` LazyColumn key | `key = { "${it.constellation.constellationType}_${it.svid}" }` | Must use `constellationType` (Int), not `label` (String). UNKNOWN constellation has cross-system svid overlaps. **Never use label + svid**. |
| `GpsViewModel.kt` network monitor | `registerDefaultNetworkCallback` + `checkNetworkImmediate()` | v1.6.2 used `registerNetworkCallback(NetworkRequest)` — callbacks didn't fire on some devices. `registerDefaultNetworkCallback` is more reliable; pair with active query to avoid races. |
| `GpsRepository.kt` NaN sanitization | `status.getCn0DbHz(i).let { if (it.isNaN() \|\| it < 0) 0f else it }` | `getCn0DbHz` returns NaN when a satellite has no signal. `coerceIn` is a no-op on NaN, causing SNR bar and avgSnr calculation errors. |
| `WorldMapGrid.kt` Base64 bitmap | `bitmap: ByteArray` + `isLand(x, y)` | This is a pre-generated 720×360 land bitmap. **Do not hand-edit bytes**. Regenerate via `tools/map/generate_world_map_v2.js` if coastlines need updating. |
| ~~`FullscreenMapScreen.kt` landscape~~ | Removed in v1.11 | Fullscreen map mode was removed with the five-tab IA rework; the Map tab is itself full-bleed. |

#### 3. Common Issues & Troubleshooting

**1. Map won't drag / zoom drifts**
- Check if `DotMatrixMap` is nested in `ScrollView`/`Column` without `.clipToBounds()` — parent intercepts touch events
- Check if `detectTransformGestures` was replaced with manual `awaitPointerEventScope` — the latter is extremely error-prone in Compose 1.5.x, **always use the native API**
- Check if anchored zoom formula includes `oldLeft`/`newLeft` — omission causes top-left drift

**2. Satellites screen crashes on entry**
- 99% of the time, LazyColumn keys are not unique. Check `GpsRepository.updateSatelliteData()` for `(constellationType, svid)` dedup
- Check `SatellitesScreen` `items(key = ...)` uses `constellationType` (Int), not `label` (String)
- Check for NaN SNR — `coerceIn` is a no-op on NaN; must check `isNaN()` first

**3. Online mode shows "waiting for network" after toggle**
- `registerDefaultNetworkCallback` must be paired with `checkNetworkImmediate()` active query
- `setOnlineMode()` must call `repository.restart()` to restart GPS monitoring
- Call `checkNetworkImmediate()` immediately on toggle — don't wait for callback

**4. Map distortion / city label misalignment**
- Check if `gridStartX` has `% cellW` added — remove it
- Check if `latLngToCanvas` has `+ cellW/2` added — remove it
- Check `mapW`/`mapH` follows fixed 720:360 aspect ratio — don't stretch to actual canvas dims

**5. Build failure: Java / SDK not found**
- `JAVA_HOME` must point to JDK 17 (path: `C:/Users/Fox/.workbuddy/android-tools/jdk-17.0.19+10`)
- `local.properties` must have `sdk.dir` pointing to Android SDK root
- Gradle 8.2 + Kotlin 1.9.21 + Compose BOM 2023.10.01 is the verified combo — **do not upgrade casually**

**6. GitHub Release Chinese text garbled**
- PowerShell heredoc with curl `--data-binary` corrupts UTF-8 encoding
- Fix: write JSON to a standalone `.json` file, use `curl -d @file.json`

#### 4. Maintenance Workflow Rules

1. **Read before edit**: Read the full file before modifying anything; don't guess from function names
2. **Small steps**: Change one feature at a time, build & verify, then proceed
3. **Preserve comments**: `// 关键` / `// do not modify` comments encode historical lessons — keep them
4. **Version bump**: Increment `versionCode` by 1, `versionName` per semver
5. **APK naming**: `TelemetryPro_v{versionName}.apk`, configured via `outputFileName` in `build.gradle.kts`
6. **Build command**:
   ```bash
   export JAVA_HOME="C:/Users/Fox/.workbuddy/android-tools/jdk-17.0.19+10"
   cd D:/workbuddy/gps/TelemetryPro
   ./gradlew assembleDebug
   ```
7. **Release flow**: commit → push main → create tag → GitHub API create Release → upload APK
8. **Testing checklist**: indoor (no fix) + outdoor (with fix) + Map tab pan/zoom + enter Satellites with satellites visible

#### 5. Special Guidance for AI Maintainers

> If you are an AI assistant taking over this project, pay special attention:

1. **Do NOT "optimize" the map gesture code**. `detectTransformGestures` + anchored zoom is the final solution after four iterations. Any "simplification" will introduce bugs.
2. **Do NOT add half-cell offset to `latLngToCanvas`**. `gx` is a continuous float coordinate; `+ cellW/2` is wrong. It misaligns city labels with land dots.
3. **Do NOT add modulo to `gridStartX`**. Kotlin `%` returns negative for negative operands, breaking grid positioning.
4. **Do NOT change LazyColumn key to `label + svid`**. UNKNOWN constellation has cross-system svid overlaps; must use `constellationType` (Int).
5. **Do NOT use `registerNetworkCallback(NetworkRequest)`**. Callbacks don't fire on some devices; must use `registerDefaultNetworkCallback`.
6. **Do NOT remove NaN checks**. `getCn0DbHz()` and `coerceIn()` behave unintuitively with NaN.
7. **Do NOT put the map inside a ScrollView**. Parent components intercept single-finger drag events.
8. **Do NOT upgrade Gradle / Kotlin / Compose versions** without thorough testing. The current combo is verified stable.
9. **Read `D:/workbuddy/gps/.workbuddy/memory/` logs before modifying** to understand historical decisions and pitfalls.
10. **Always install and test after building** — compilation success ≠ functional correctness. Map gestures, Satellites crashes, and network status issues only manifest at runtime.

#### 6. Data Flow Detail

```
Android GNSS HAL
      │
      ▼
LocationManager
      │
      ├── LocationListener (1s interval)
      │     └── onLocationChanged → updateLocationData()
      │           └── Update lat/lng/speed/altitude → _locationState
      │
      ├── GnssStatus.Callback
      │     └── onSatelliteStatusChanged → updateSatelliteData()
      │           └── Dedup + NaN sanitize + group stats → _locationState.satellites
      │
      └── NMEAListener
            └── onNmeaMessage → _nmeaBuffer (only if nmeaLoggingEnabled)
                  └── Rolling buffer (max 30 lines) → _locationState.nmeaLogLines

GpsViewModel
      │
      ├── combine(locationState, isRecording, distanceKm, trackPoints)
      │     └── → state: StateFlow<LocationState>  (single UI data source)
      │
      ├── observeGpsForTracking()
      │     └── locationState.collect → trackRepository.appendPoint() (when recording)
      │
      └── monitorNetwork()
            └── registerDefaultNetworkCallback + checkNetworkImmediate
                  └── → isNetworkAvailable: StateFlow<Boolean>

UI Screens
      └── collectAsState() → Compose recomposition → Canvas rendering
```

**Update frequency**: LocationListener fires every 1 second; GnssStatus fires on each satellite status change (typically 1–4s). UI recomposition is driven by StateFlow — no manual invalidation needed.


### Changelog



#### v1.11.1 (2026-12-23)

- **底部导航选中标识强化**: 选中页签琥珀底亮片 + 实心图标 + 加粗亮色文字，未选中保持灰阶 — 一眼可辨当前功能页
- **世界地图定位信标**: 我的位置改为呼吸脉冲琥珀信标（扩散光圈 + 白色热核），在密集点阵中一眼锁定；航向箭头同步加大

#### v1.11.1 (2026-12-23)

- **Bottom-nav selection made unmistakable**: selected tab = bright amber pill + filled icon + bold label; unselected stays dim grey
- **World-map position beacon**: my location is now a breathing amber beacon (expanding halo + white hot core) that pops against the dot matrix; heading arrow enlarged to match

#### v1.11.0 (2026-12-23)

- **全面重构**: UI 按 Apple HIG 视觉规范重设计 — 深空仪器主题（分层表面 + 单一琥珀强调色 + 等宽字体数据），信息架构重组为 位置 / 地图 / 卫星 / 轨迹 / 设置 五页
- **离线世界地图（飞行模式）**: 209 个分级城市（中英双语）、最近大城市卡片（距离 + 八方位 + 虚线连线）、经纬网格、录制轨迹叠加 — 飞机上即可知道自己在哪个城市附近，完全离线
- **真实单位系统**: 速度（km/h / mph / kn）、高度（m / ft）、距离（km / mi）持久化并全局生效；垂直速度跟随高度单位（m/s / ft/s）
- **真实垂直速度**: 由高度差滑动窗口（12s）+ EMA 平滑计算，替代硬编码占位值
- **排序完善**: 卫星清单支持 信号/星座/编号/仰角 × 升降序；历史轨迹支持 时间/距离/时长/名称 排序，均持久化
- **轨迹存储 v2**: JSON 文件存储（原子写入、后台加载合并），名称不再受 CSV 限制；旧 SharedPreferences 自动迁移并保留备份
- **回溯增强**: 开始前确认（含与轨迹端点距离提示与偏航警告）、已走/剩余/下一航点统计、偏航红圈
- **删除确认**: 轨迹删除与回溯启动均加入确认对话框
- **隐私收紧**: 移除 ACCESS_BACKGROUND_LOCATION 权限（仅前台定位）
- **诚实化清理**: 移除假数据趋势页（真实诊断折叠进位置页"定位来源"）、死按钮（导出/清缓存）与假单位选择器

#### v1.11.0 (2026-12-23)

- **Full overhaul**: UI redesigned against Apple HIG lenses — deep-space instrument theme (layered surfaces, single amber accent, monospace data); IA reorganized into Position / Map / Satellites / Tracks / Settings
- **Offline world map (flight mode)**: 209 tiered cities (bilingual), nearest-major-city card (distance + 8-wind bearing + dashed tie-line), graticule, live track overlay — works entirely offline at 10,000 m
- **Real unit system**: speed (km/h / mph / kn), altitude (m / ft), distance (km / mi) persisted and applied app-wide; vertical speed follows the altitude unit (m/s / ft/s)
- **Real vertical speed**: computed from a 12 s sliding window of altitude deltas with EMA smoothing — replaces the hardcoded placeholder
- **Sorting done right**: satellites sortable by signal / constellation / PRN / elevation × asc/desc; track history by time / distance / duration / name — all persisted
- **Track storage v2**: JSON file store (atomic writes, background load + merge); names are no longer CSV-constrained; legacy SharedPreferences auto-migrated and kept as backup
- **Backtrack upgrades**: confirmation dialog with distance-to-end hint and mismatch warning, walked/remaining/next-waypoint stats, off-path ring
- **Delete confirmations**: track deletion and backtrack start now confirm first
- **Privacy tightened**: ACCESS_BACKGROUND_LOCATION removed (foreground-only)
- **Honesty pass**: fake-data trends page removed (real diagnostics folded into Position → “Fix source”), dead buttons and fake unit pickers removed

#### v1.8.3 (2026-06-25)

- **GNSS 坐标格式统一**: 经纬度现在使用相同字号（TelemetryMd 18sp）、相同颜色（PrimaryFixedDim 黄色）、单位（°N/°E）统一为 LabelCaps 灰色并显示在数字右侧同行
- **ReadoutTile 增强**: 新增 `secondaryValue` / `secondaryUnit` 参数，支持以与主值完全相同的样式渲染第二行数据

#### v1.8.3 (2026-06-25)

- **GNSS coords unified**: Latitude and longitude now share identical formatting (TelemetryMd 18sp, PrimaryFixedDim yellow). Unit labels (°N/°E) both use LabelCaps gray, displayed inline to the right of the value.
- **ReadoutTile enhancement**: Added `secondaryValue` / `secondaryUnit` params for rendering a second value line in the same style as the primary value.

#### v1.8.2 (2026-06-25)

- **仪表盘面板等高**: 所有 Row 内的面板添加 `fillMaxHeight()`，同行面板自动等高对齐
- **GNSS 坐标 °N 位置**: 从纬度数字下方移到右侧同行（`unitInline = true`）

#### v1.8.2 (2026-06-25)

- **Equal-height dashboard tiles**: All tiles in a Row now use `fillMaxHeight()` for automatic height alignment
- **GNSS °N position**: Moved from below latitude value to inline right (`unitInline = true`)

#### v1.8.1 (2026-06-25)

- **地图拖动性能优化**: 预渲染整个点阵地图到 `ImageBitmap`（1440×720），每帧仅一次 `drawImage` GPU 调用，彻底消除拖动时的 GC 卡顿
- **星座统计卡片精简**: 移除 SNR 长条和 avgSnr 数字，仅保留星座名 + 连接数
- **卫星数缩小**: 从 DisplayData 48sp 改为 TelemetryMd 18sp，宽度与上方地面速度对齐

#### v1.8.1 (2026-06-25)

- **Map drag performance**: Pre-rendered entire dot-matrix map to `ImageBitmap` (1440×720). Each frame is now a single `drawImage` GPU call — eliminates GC pressure that caused stutter during pan/zoom.
- **Constellation card simplified**: Removed SNR bars and avgSnr number, showing only constellation name + satellite count
- **Sat count compact**: Reduced from DisplayData 48sp to TelemetryMd 18sp, width aligned with ground speed tile above

#### v1.8.0 (2026-06-25)

- **高精度点阵地图**: 网格从 360×170 升级到 720×360（0.5°/cell，~55km 精度），数据源改用 Natural Earth 50m land polygons
- **移除南极洲**: 纬度覆盖从 ±85° 调整为 +85° ~ -60°，提高有效区域密度
- **Base64 编码网格**: 避免 JVM MethodTooLargeException，源码从 32K+ 行压缩至 242 行
- **自有签名**: 生成 foxtang-release keystore（RSA 2048，25 年有效期），配置 release 签名

#### v1.8.0 (2026-06-25)

- **High-res dot-matrix map**: Grid upgraded from 360×170 to 720×360 (0.5°/cell, ~55km precision). Data source replaced with Natural Earth 50m land polygons (1420 polygons, 60669 vertices).
- **Antarctica removed**: Latitude coverage adjusted from ±85° to +85° ~ -60° for denser useful coverage.
- **Base64-encoded grid**: Avoids JVM MethodTooLargeException. Source code reduced from 32K+ lines to 242 lines.
- **Self-signed release**: Generated foxtang-release keystore (RSA 2048, 25-year validity) with proper release signing config.

#### v1.7.6 (2026-06-25)

- **澳大利亚/东南亚地图修复**: 修复 WorldMapGrid 中澳大利亚大陆缺失、南大洋虚假陆地的 bug，悉尼/墨尔本/珀斯/达尔文等城市现正确显示为陆地
- **地图最大缩放提升**: 从 10x 提升至 30x，初始缩放从 3x 提升至 5x，点阵加密最高支持 6×6 子网格
- **地图点阵更进一步加密**: 缩放 ≥6x 时 4×4 子网格，≥12x 时 6×6 子网格

#### v1.7.6 (2026-06-25)

- **Australia/SE Asia grid fix**: Fixed WorldMapGrid bitmap — Australia continent added, phantom Southern Ocean landmass removed. Sydney/Melbourne/Perth/Darwin now correctly shown as land
- **Map max zoom**: Increased from 10x to 30x, initial scale from 3x to 5x. Dot density up to 6x6 sub-grid at highest zoom

#### v1.7.5 (2026-06-25)

- **星座面板优化**: 每个星座系统前添加国旗 Emoji 标识（🇺🇸 GPS、🇷🇺 GLONASS、🇨🇳 北斗等），文字缩小为 CodeSm，布局更紧凑
- **Dashboard 对齐**: 卫星数面板改用 weight(0.35f) 与星座卡片自动对齐
- **语言切换优化**: 移除 Runtime.exit(0)，语言切换流程更干净稳定
- **地图点阵加密**: 缩放 ≥2x 时自动使用 2×2 子网格，≥4x 时 3×3 子网格，大陆轮廓更完整

#### v1.7.5 (2026-06-25)

- **Constellation panel**: Added country flag emoji for each system (🇺🇸 GPS, 🇷🇺 GLONASS, 🇨🇳 BeiDou, etc.), compact layout with CodeSm text
- **Dashboard alignment**: Satellite count panel now uses weight(0.35f) to align with constellation card
- **Language switch**: Removed Runtime.exit(0) for cleaner activity recreation
- **Map dot density**: Sub-cell sampling at 2×2 (scale ≥2x) and 3×3 (scale ≥4x) for more complete coastlines

#### v1.7.4 (2026-06-25)

- **Dashboard 布局调整**: GNSS 坐标 + 定位精度左右并排；星座统计 + 卫星数改为左右并排放置
- **地图默认缩放**: 初始缩放从 1.3x 提升至 3.0x（国家/大陆范围），最大缩放上限提升至 10.0x，城市标签在更高缩放下自动显示名称

#### v1.7.4 (2026-06-25)

- **Dashboard layout**: GNSS coordinates + accuracy side by side; constellation stats + satellite count now left-right aligned
- **Map zoom**: Default scale increased from 1.3x to 3.0x (country/continent range), max zoom increased to 10.0x. City labels visible at higher zoom levels.


#### v1.7.3 (2026-06-25)

- **修复**: 网络状态检测 — 添加 `ACCESS_NETWORK_STATE` 权限声明，解决在线模式下始终显示「等待网络连接」的问题
- **修复**: 移除网络模式切换时「重新启动 GPS 后生效」的 Toast 提示，切换后自动生效，无需用户操作

#### v1.7.3 (2026-06-25)

- **Fix**: Network status detection — added `ACCESS_NETWORK_STATE` permission declaration so ConnectivityManager can properly query network state. Resolves waiting for network stuck in online mode.
- **Fix**: Removed the misleading restart GPS to apply toast when toggling network mode. The switch now takes effect automatically.

### Development Lessons Learned

This section documents non-trivial problems encountered during development and their solutions, to help future contributors avoid the same pitfalls.

#### 1. Dot-matrix map accuracy

**Problem**: The initial 360×170 grid (~1°/cell, 111km at equator) with hand-written simplified polygons produced severely distorted coastlines. Only 3-4 cells fell within a 400km range — insufficient for city-level positioning.

**Solution**: Upgraded to 720×360 grid (0.5°/cell, ~55km) using Natural Earth 50m land polygons (1420 polygons, 60669 vertices). Latitude coverage trimmed to +85° ~ -60° to remove unused Antarctica.

**Takeaway**: Never hand-write geographic data — use authoritative open datasets (Natural Earth, GADM). The generation script uses a 72×36 coarse spatial index, reducing point-in-polygon testing for 1420 polygons from minutes to ~12 seconds.

#### 2. JVM MethodTooLargeException

**Problem**: The 720×360 grid = 32,400 bytes. Written as `byteArrayOf(0.toByte(), 1.toByte(), ...)` in Kotlin source, the compiled `<clinit>` method exceeded the 64KB bytecode limit — build failed.

**Solution**: Encode the bitmap as a Base64 string constant + lazy decode at runtime. Source code shrank from 32,422 lines to 242 lines.

**Takeaway**: The Android compiler enforces a 64KB per-method bytecode limit. For large binary data, use Base64/String encoding with lazy decode instead of expanding `byteArrayOf(...)`.

#### 3. Map drag stutter (GC pressure)

**Problem**: After the precision upgrade in v1.8.0, dragging the map became noticeably stuttery. Profiler showed 40K-160K `Offset` object allocations per frame, generating ~240MB/s GC pressure at 60fps.

**Root cause**: Each frame rebuilt a list of visible land cells via `buildList`, creating 1-16 `Offset` objects per cell, then called `drawPoints`.

**Solution**: Pre-render the entire dot-matrix map to an `ImageBitmap` (1440×720, ~4MB) once at composition. Each frame then issues a single `drawImage` GPU call — zero per-frame allocations.

**Takeaway**: Compose Canvas `drawPoints` is efficient for drawing, but building the point list allocates many temporary objects. For static/semi-static content, pre-render to `ImageBitmap` and use `drawImage` — GPU hardware-accelerated scaling, zero GC pressure.

#### 4. APK signing

**Problem**: The first `assembleRelease` build produced an APK that Android refused to install: "安装包未包含任何证书" (package contains no certificate).

**Root cause**: The `release` build type had no `signingConfig`. All prior versions (v1.6-v1.7) used `assembleDebug`, which uses Android's default debug certificate.

**Solution**: Generated a self-owned keystore via `keytool` (RSA 2048, 25-year validity), added a `signingConfigs { release { ... } }` block to `build.gradle.kts` reading from `keystore.properties`, and gitignored both the keystore and properties files.

**Takeaway**:
- Debug signing is for development only — production releases need a self-owned keystore.
- The keystore is the app's identity credential. **If lost, you cannot publish updates** (users can't overwrite-install). Back it up securely.
- Never hardcode signing passwords in `build.gradle.kts` — use a separate `keystore.properties` file with gitignore.

#### 5. Gradle Kotlin DSL imports

**Problem**: Using `java.util.Properties()` in `build.gradle.kts` threw `Unresolved reference: util`.

**Solution**: Kotlin DSL does not auto-import `java.util` — add an explicit `import java.util.Properties` at the top of the file.

**Takeaway**: Gradle Kotlin DSL has far fewer implicit imports than Groovy DSL. On `Unresolved reference`, check whether an explicit import is needed first.

#### 6. Dashboard layout consistency

**Problem**: In the GNSS coordinates tile, latitude used the `value` param (TelemetryMd 18sp, yellow) while longitude used `subLabel` (CodeSm 12sp, gray) — resulting in mismatched font size, color, and unit placement between lat and lon.

**Solution**: Added `secondaryValue` / `secondaryUnit` params to `ReadoutTile`, rendering the longitude as a second row in the exact same style as the primary value.

**Takeaway**: "Secondary data" ≠ "smaller data". When two values are semantically equal (e.g., latitude vs longitude), render them with identical styling rather than reusing a semantically different `subLabel`.

#### 7. Equal-height tiles in a Row

**Problem**: `ReadoutTile`s in the same `Row` had different heights because their content had different line counts.

**Solution**: Add `.fillMaxHeight()` to each tile's modifier — tiles in the same Row auto-align to the tallest.

**Takeaway**: Compose `Row` does not stretch children to equal height by default (unlike CSS Flexbox `align-items: stretch`). Explicit `fillMaxHeight()` is required.

### Permissions

```xml
ACCESS_FINE_LOCATION   -- GNSS coordinates
ACCESS_COARSE_LOCATION -- fallback
ACCESS_NETWORK_STATE   -- network availability (online-mode status)
```

As of v1.11, neither `ACCESS_BACKGROUND_LOCATION` nor `INTERNET` is requested — foreground-only, zero network transmission.

### License

MIT — see [LICENSE](LICENSE).

