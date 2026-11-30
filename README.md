# CustomTicket

CustomTicket 讓你在遊戲裡用箱子介面做出「門票」物品。玩家手持門票按右鍵，確認後就會執行你設定好的指令，並消耗一張門票。適合用來做兌換券、傳送票、禮包券、活動入場券等。

> **版本檢查提示**：若伺服器有安裝 [HttpHub](https://github.com/clre20/HttpHub)，本插件自動由 HttpHub 集中處理版本檢查與管理員登入通知，避免各插件自開連線與背景執行緒。

## 功能特性

- **用介面建立門票**：
  * 不用改設定檔，在遊戲裡點一點就能做好
  * 任何物品都能當門票：點一下背包裡的物品，就會用它的樣子當門票
  * 自訂名稱與描述，支援顏色代碼
- **使用前先確認**：
  * 玩家右鍵後跳出確認視窗，顯示你寫的提示詞；選「是」才會使用，選「否」什麼都不會發生
- **指令與限制**：
  * 可以設定多條指令，使用門票時依序執行
  * 使用權限（選用）：只有擁有指定權限的玩家能使用
  * 冷卻時間（選用）：限制同一位玩家多久才能再用一次同一種門票；冷卻會存檔，重啟後不會被繞過
  * 發光效果（選用）：讓門票看起來像附魔過一樣發光
- **修改後自動更新**：編輯門票後，玩家手上、箱子裡已經發出去的門票也會換成新的樣子
- **設定與訊息**：
  * 所有顯示文字都在 `messages.yml`，預設為繁體中文
  * 門票檔放在 `data/`，可以用子資料夾分類
  * 插件更新後，新增的設定項目會自動加進原本的檔案，不會覆蓋你改過的內容

## 指令與權限

主指令為 `/cticket`，別名 `/ct`、`/c-ticket`。

| 指令 | 說明 | 執行端 | 權限節點 | 預設 |
| :--- | :--- | :--- | :--- | :--- |
| `/ct`、`/ct version` | 查看版本並檢查 GitHub 更新 | 玩家／控制台 | `customticket.version` | OP |
| `/ct help` | 顯示指令說明 | 玩家／控制台 | `customticket.admin` | OP |
| `/ct create <名稱>` | 建立新門票 | 玩家 | `customticket.admin` | OP |
| `/ct edit <名稱>` | 編輯門票 | 玩家 | `customticket.admin` | OP |
| `/ct del <名稱>` | 刪除門票（也可以用 `/ct delete`） | 玩家／控制台 | `customticket.admin` | OP |
| `/ct give <名稱> [玩家] [數量]` | 給予門票，不填玩家是給自己，不填數量是 1 張 | 玩家／控制台 | `customticket.admin` | OP |
| `/ct list` | 查看所有門票，點擊名稱可快速填入給予指令 | 玩家／控制台 | `customticket.admin` | OP |
| `/ct reload` | 重新載入設定、訊息與門票 | 玩家／控制台 | `customticket.admin` | OP |
| （手持門票右鍵） | 使用門票 | 玩家 | `customticket.use` | 所有人 |

> - 門票名稱只能使用英文字母、數字、底線 `_` 和減號 `-`；這個名稱只用在指令裡，遊戲中顯示的名字可以另外設定成中文
> - 有 `customticket.version` 的管理員登入 3 秒後，若有新版本會收到提醒

## 使用範例

### 1. 建立門票

1. 輸入 `/ct create vip`，打開門票編輯介面
2. **左鍵點擊你背包裡的物品**，設定成門票物品（不會拿走你的物品）
3. 點擊介面上的按鈕設定以下項目，需要打字的會請你在聊天欄輸入：
   - **門票名稱**：門票在遊戲中顯示的名字
   - **門票描述**：物品下方的說明文字，用 `|` 分隔多行
   - **右鍵執行的指令**：可以新增多條，也能修改、刪除、調整順序
   - **提示詞**：確認視窗上顯示的文字，用 `|` 分隔多行
   - **使用權限**、**冷卻時間**、**附魔光效**：不需要可以不設
4. 點「確定並儲存」就完成了
5. 用 `/ct give vip` 拿一張來試試看

小提醒：
- 介面裡所有操作都使用**滑鼠左鍵**
- 在聊天欄輸入時，打 `取消` 或 `cancel` 可以放棄這次輸入
- 編輯到一半直接關掉介面，這次的修改不會被儲存

### 2. 指令的寫法

每條指令前面可以加上標籤，決定由誰來執行：

| 標籤 | 說明 |
|---|---|
| `[console]` | 由伺服器後台執行（不加標籤時預設就是這個） |
| `[player]` | 由玩家自己執行，會受玩家本身的權限限制 |
| `[op]` | 暫時給玩家管理員身分執行，執行完立刻取消。**預設關閉**，要在 config.yml 把 `commands.allow-op-prefix` 改成 `true`；關閉時以玩家身分執行 |
| `[message]` | 不是指令，而是傳一段訊息給玩家 |

指令中可以使用以下文字，執行時會自動換成對應的內容：

| 文字 | 會換成 |
|---|---|
| `%player%` | 玩家名稱 |
| `%uuid%` | 玩家的 UUID |
| `%world%` | 玩家所在的世界 |
| `%x%` `%y%` `%z%` | 玩家所在的座標 |

```
[console] give %player% diamond 5
[console] title %player% title "歡迎！"
[player] spawn
[message] &a兌換成功！
```

指令開頭的 `/` 加不加都可以。

## 設定檔

`config.yml`：

| 項目 | 說明 |
| :--- | :--- |
| `update-checker.check-on-startup`、`update-checker.notify-on-join` | 版本檢查 |
| `chat-input-timeout` | 聊天欄輸入的等待秒數 |
| `commands.allow-op-prefix` | 是否允許 `[op]` 標籤（預設關閉） |
| `storage.save-interval-seconds` | 冷卻資料的存檔間隔 |

- 所有顯示文字都在 `plugins/CustomTicket/messages.yml`
- 門票資料存在 `plugins/CustomTicket/data/<名稱>.yml`，每張門票一個檔案，可放進子資料夾分類
- 冷卻資料存在 `plugins/CustomTicket/cooldowns/cooldowns.yml`

## 注意事項

- 刪除門票後，玩家手上的舊門票會無法使用，右鍵時顯示「此門票已失效」
- 同一張門票同一時間只能由一位管理員編輯

## 支援版本

- Paper 1.21.x、26.x

GitHub：https://github.com/clre20/CustomTicket

---

# CustomTicket

CustomTicket lets you create "ticket" items in game with a chest menu. When a player holds a ticket and right-clicks, they confirm, the commands you set up run, and one ticket is used up. Useful for redeem coupons, teleport tickets, gift vouchers, event passes and more.

> **Update Checker**: When [HttpHub](https://github.com/clre20/HttpHub) is installed, update checks and admin join notices are handled centrally by HttpHub, so each plugin doesn't open its own connections and background threads.

## Features

- **Create tickets with a menu**:
  * No config editing — just click through it in game
  * Any item can be a ticket: click an item in your inventory and the ticket uses its look
  * Custom name and description with color codes
- **Confirmation before use**:
  * After right-clicking, players see a window with your prompt text; "Yes" uses the ticket, "No" does nothing
- **Commands & limits**:
  * Multiple commands, run in order when the ticket is used
  * Use permission (optional): only players with a given permission can use it
  * Cooldown (optional): how often the same player can use the same kind of ticket; cooldowns are saved, so a restart doesn't skip them
  * Glow (optional): makes the ticket shine like an enchanted item
- **Auto-update after editing**: tickets already handed out (in inventories or chests) change to the new look too
- **Config & messages**:
  * All text is in `messages.yml`, Traditional Chinese by default
  * Ticket files live in `data/` and can be grouped into sub-folders
  * After an update, new settings are added to your files automatically without overwriting your changes

## Commands & Permissions

Main command: `/cticket`, aliases `/ct`, `/c-ticket`.

| Command | Description | Executor | Permission Node | Default |
| :--- | :--- | :--- | :--- | :--- |
| `/ct`, `/ct version` | Show the version and check GitHub for updates | Player / Console | `customticket.version` | OP |
| `/ct help` | Show command help | Player / Console | `customticket.admin` | OP |
| `/ct create <name>` | Create a ticket | Player | `customticket.admin` | OP |
| `/ct edit <name>` | Edit a ticket | Player | `customticket.admin` | OP |
| `/ct del <name>` | Delete a ticket (`/ct delete` also works) | Player / Console | `customticket.admin` | OP |
| `/ct give <name> [player] [amount]` | Give tickets; no player gives to yourself, no amount gives 1 | Player / Console | `customticket.admin` | OP |
| `/ct list` | List all tickets; click a name to fill in the give command | Player / Console | `customticket.admin` | OP |
| `/ct reload` | Reload settings, messages and tickets | Player / Console | `customticket.admin` | OP |
| (right-click with a ticket) | Use a ticket | Player | `customticket.use` | Everyone |

> - Ticket names may only use English letters, digits, `_` and `-`; the name is only used in commands, and the in-game display name can be set separately in any language
> - Admins with `customticket.version` get a notice 3 seconds after joining when a new version is out

## Usage Examples

### 1. Create a ticket

1. Type `/ct create vip` to open the ticket editor
2. **Left-click an item in your inventory** to use it as the ticket item (your item isn't taken)
3. Click the buttons to set the following; when typing is needed you'll be asked in chat:
   - **Ticket name**: the name shown in game
   - **Ticket description**: text under the item; use `|` to split lines
   - **Commands run on right-click**: add as many as you need, and edit, delete or reorder them
   - **Prompt text**: text in the confirmation window; use `|` to split lines
   - **Use permission**, **cooldown**, **glow**: leave them unset if you don't need them
4. Click "確定並儲存" (Confirm and Save) and you're done
5. Use `/ct give vip` to get one and try it

Tips:
- Every action in the menus uses the **left mouse button**
- While typing in chat, enter `取消` or `cancel` to give up the input
- Closing the menu halfway through editing discards your changes

### 2. Writing commands

Put a tag in front of each command to choose who runs it:

| Tag | Description |
|---|---|
| `[console]` | Run by the server console (the default when no tag is given) |
| `[player]` | Run by the player, limited by their own permissions |
| `[op]` | Run by the player with temporary operator status, removed right after. **Off by default**: set `commands.allow-op-prefix: true`; otherwise it runs as the player |
| `[message]` | Not a command; sends a message to the player |

These are replaced when the command runs:

| Text | Replaced with |
|---|---|
| `%player%` | Player name |
| `%uuid%` | Player UUID |
| `%world%` | The player's world |
| `%x%` `%y%` `%z%` | The player's coordinates |

```
[console] give %player% diamond 5
[console] title %player% title "Welcome!"
[player] spawn
[message] &aRedeemed successfully!
```

The leading `/` is optional.

## Configuration

`config.yml`:

| Option | Description |
| :--- | :--- |
| `update-checker.check-on-startup`, `update-checker.notify-on-join` | Update checks |
| `chat-input-timeout` | Seconds to wait for chat input |
| `commands.allow-op-prefix` | Allow the `[op]` tag (off by default) |
| `storage.save-interval-seconds` | How often cooldowns are saved |

- All text is in `plugins/CustomTicket/messages.yml`
- Ticket data is in `plugins/CustomTicket/data/<name>.yml`, one file per ticket, and can be grouped into sub-folders
- Cooldowns are saved in `plugins/CustomTicket/cooldowns/cooldowns.yml`

## Notes

- After a ticket is deleted, old copies can't be used anymore; right-clicking shows "此門票已失效" (this ticket is no longer valid)
- Only one admin can edit the same ticket at a time

## Supported Versions

- Paper 1.21.x, 26.x

GitHub: https://github.com/clre20/CustomTicket
