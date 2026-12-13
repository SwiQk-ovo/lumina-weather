# update/

远程更新文件目录。

- `version.json`：APK 更新清单，默认通过 GitHub Release 的 `latest/download/version.json` 提供；本目录作为 raw 兜底。
- `theme.json`：主题/文案/功能开关热更新包。

发布时由 `scripts/make-release.ps1` 自动覆盖 `version.json`。  
`theme.json` 可手动编辑，推送 main 后 App 下次启动/手动检查时生效。

字段说明见 [`../docs/05-更新与热更新.md`](../docs/05-更新与热更新.md)。
