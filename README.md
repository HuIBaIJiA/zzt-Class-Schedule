# Pink Day Schedule

一个使用 Java + TeaVM 编写、可直接部署到 Cloudflare Pages 的课程表与每日事项网站。Java 源码会编译为浏览器可执行的 JavaScript。

## 本地预览

```powershell
.\.tools\apache-maven-3.9.11\bin\mvn.cmd package
java --add-modules jdk.httpserver server/StaticServer.java dist 4173
```

在 VS Code 中也可以运行默认构建任务 `Build Java for Cloudflare`，或运行 `Preview with Java` 完成构建并启动预览。

## 部署到 Cloudflare Pages

```powershell
npx wrangler pages deploy dist --project-name pink-day-schedule
```

Cloudflare Pages 不运行 JVM，因此 TeaVM 会在构建时把 `src/main/java` 中的 Java 编译为 `dist/app.js`。数据通过 `localStorage` 保存在当前设备中。
