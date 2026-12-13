# 发布签名（务必离线备份）

- `lumina-release.jks`：项目固定发布签名，密码在 `keystore.properties`。
- 只有同一签名的 APK 才能覆盖安装；丢失后无法对已安装用户发布更新。
- 请把 `lumina-release.jks` 和 `keystore.properties` 备份到密码管理器或离线磁盘。
- 不要提交到公开仓库；`.gitignore` 已忽略 `keystore/*.jks` 与 `keystore.properties`。
- GitHub Actions 发布时使用 Secrets：
  - `KEYSTORE_BASE64`：`lumina-release.jks` 的 base64
  - `KEYSTORE_PASSWORD`
  - `KEY_ALIAS` = `lumina`
  - `KEY_PASSWORD`
