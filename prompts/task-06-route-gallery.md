# 任务卡 06：路线节点相册与到达点亮

> 状态：已完成（2026-11-27）

## 目标

提升前往冒险流程的视觉体验：展示 7 节点路线，每个节点配置 2–3 张本地参考图；用户按服务端规则到达节点后自动点亮并解锁相册。

## 范围

- V6 `adventure_location_photo` 与海子沟 20 张图片种子。
- 后端地点相册 DTO、路线节点 `visited/current/explored` 与服务端足迹计算。
- 前端桌面三栏：左侧路线地图、中央节点相册、右侧状态与行动；支持左右切图、动图切换、总结页足迹缩略图。
- 本地 WebP/MP4 派生资源与素材标注。

## 关键约束

- 节点激活只来自实例当前地点与行动日志，不信任前端点击。
- 图片为本地游戏意境参考，不冒充实际地点实景。
- 未到达节点不得通过缩略图或前端参数提前解锁。
- 不新增第三方热链、不需要的依赖或运行时图片处理服务。

## 验收

- [x] 7 节点均有 2–3 张图片，共 20 张 WebP、10 个 MP4。
- [x] 起点默认点亮；移动后目标节点自动点亮；探索状态同步。
- [x] 左侧节点与中央相册联动；图片可左右切换，已到访节点可回看。
- [x] 可选行动与资源状态集中到右侧栏。
- [x] 总结页足迹带相册缩略图。
- [x] 足迹单测 3 项、路线相册冒烟 7 项、后端测试、前端构建与 Playwright 验证通过。

## 验证

```powershell
$env:JAVA_HOME = 'D:\devtools\jdk21\jdk-21.0.12.1'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
cd trailmate-server
mvn test

cd ..\trailmate-web
npm.cmd run build

cd ..
powershell -ExecutionPolicy Bypass -File scripts/journey-gallery-smoke.ps1
```
