# Controller Mapper

## English

**Controller Mapper** turns a controller into a keyboard and mouse inside Minecraft. Each button, stick direction and trigger can press any key, any mouse button or any of the game's key mappings, move the mouse or turn the wheel.
The game cannot tell these from the real keyboard and mouse, so other mods' key mappings work as they are. Nothing is sent to the rest of your system.

### Who it is for

- Players who already map a controller to the keyboard with a tool such as JoyToKey, and want that inside the game.
- Players who use a controller together with the mouse and keyboard.
- It is not a console-style controller mode (on-screen controller menus, button prompts, a virtual cursor as on Bedrock Edition). For that, a mod such as Controlify suits better.

Every output ends up as a key or mouse button. If a key is bound to more than one control in the game's Controls, all of them react, as they would to the real key.

### One screen: input → role → output

- Each row is one role: the controller input on the left, the role's name in the middle, the keyboard and mouse output on the right.
- Click the left button and press something on the controller to set the input. Click the right button and press a key or mouse button to set the output. There are no button numbers to learn.
- "Set All by Pressing" goes down the rows and takes one press for each. Enter skips a row, Delete or Backspace goes back one, Escape ends it.
- Rows can be added, duplicated, renamed, cleared and deleted. The "..." at the end of a row opens its details.
- Open it from the game's Controls screen ("Controller Mapping...") or from Mod Menu.

### Outputs

- **Key / Mouse Button**: a key, or the left, middle or right button.
- **Key Mapping**: whatever key that control is bound to now, so it follows changes in Controls.
- **Mouse Movement**: a set distance for each press, or a speed by how far a stick is tilted. In the world it turns the view; on screens it moves the cursor.
- **Scroll Wheel**: a number of clicks for each press.
- **Special**: changes the other rows while held or toggled: Turbo On, Turbo Off, Change Sensitivity (view and cursor speed), Change Profile.
- Modifiers held from the controller go with clicks too: hold sneak (Shift) and click for a shift-click, with the real mouse as well.

### Modes and analog

- **Hold**, **Toggle**, **Tap Once** and **Turbo** for each row. The wheel and set mouse movements repeat while held, after a delay, as a held key does.
- **Press threshold** for sticks and triggers used as buttons. **Deadzone** and **curve** for movement by tilt.
- Toggles are let go when a screen opens (this can be switched off), and pressed again when the window gets focus back.

### Profiles and layouts

- Any number of profiles. A row can switch to another profile while held, as a toggle, or for good.
- Common layouts load the inputs at once: the standard gamepad layout, and three DirectInput layouts for pads without a known layout (generic, Logitech type, ELECOM type).
- The controller is chosen from a list, or the first one found is used. Pads with a known layout are read by that layout, the same numbers on every maker's pad; others by their own button, axis and hat numbers (shown from 1, as on the pad and in Windows).

### Default mapping

A jump, B drop, X swap offhand, Y inventory, LB / RB and D-pad left / right the hotbar (wheel), LT use, RT attack, Back player list, Start Escape, left stick click sprint, right stick click sneak, D-pad up perspective, D-pad down pick block, left stick to move, right stick to look.

### Macro features (cheating)

**Turbo** presses faster than a person could, so it is behind a switch in the general settings, "Enable Macro Features", off by default. While off, Turbo rows act as Hold. Many servers forbid this kind of feature: check the server's rules first, and use it at your own risk.
How well a fast turbo works depends on the game's tick rate and the frame rate: at high rates some presses may not register.

### Other mods and tools

- If another mod or tool also takes the controller's input, the same press may arrive twice.
- It can be installed together with Controlify, but Controlify's mouse cursor mode may not work well.

### Requirements

- Minecraft 26.1 to 26.3, each with its own file: `controller_mapper-<version>.jar` for 26.3, `+26.2` for 26.2, `+26.1` for 26.1.x. Fabric Loader 0.20.1 or later, Java 25.
- Client only. Nothing is needed on the server.
- Fabric API is not needed.
- Optional: Mod Menu, for opening the settings from the mod list.

### License

MIT.

---

## 日本語

**Controller Mapper** は、Minecraft の中でコントローラーをキーボードとマウスに変える mod。ボタン、スティックの各方向、トリガーのそれぞれに、どのキー、どのマウスのボタン、どのキー割当でも割り当てられ、マウスの移動やホイールにもできる。
ゲームからは本物のキーボードとマウスと見分けがつかないので、他の mod のキー割当もそのまま効く。システムのほかの部分には何も送らない。

### 向いている使い方

- JoyToKey などの外部ソフトで、コントローラーをキーボードに読み替えて遊んでいる人。それをゲームの中で行える。
- コントローラーを、マウスやキーボードと一緒に使う人。
- 統合版(BE)のようなコントローラー操作(コントローラー用の画面、ボタンの案内、仮想カーソル)にしたい場合には向かない。その場合は Controlify などの mod を勧める。

どの出力も、最後はキーかマウスのボタンになる。ゲームの操作設定で1つのキーを複数の操作に割り当てていれば、本物のキーと同じく、そのすべてが反応する。

### 1つの画面:入力 → 役割 → 出力

- 1行が1つの役割。左がコントローラーの入力、真ん中が役割の名前、右がキーボードとマウスの出力。
- 左のボタンを押してコントローラーを押すと入力が決まる。右のボタンを押してキーかマウスのボタンを押すと出力が決まる。ボタンの番号を覚えなくてよい。
- 「まとめて押して決める」は、上の行から順に1回ずつ押して決めていく。Enter で飛ばし、Delete か Backspace で1つ戻り、Esc で終わる。
- 行は足す・複製・名前の変更・クリア・削除ができる。行の端の「...」で詳しい設定を開く。
- ゲームの操作設定の画面(「コントローラーの割り当て…」)か、Mod Menu から開く。

### 出力

- **キー/マウスのボタン**:キーか、マウスの左・中・右。
- **キー割当**:その操作に今割り当てているキー。操作設定を変えてもずれない。
- **マウスの移動**:押すたびに決まった距離か、スティックを倒した分の速さ。世界では視点、画面ではカーソルが動く。
- **ホイール**:押すたびの目盛り数。
- **特殊機能**:押している間か切り替えで、ほかの行を変える:連射にする、連射を切る、感度を変える(視点とカーソルの速さ)、プロファイルを変える。
- コントローラーで押している修飾キーはクリックにも付く。スニーク(Shift)を押しながらのクリックがシフトクリックになる。本物のマウスでも同じ。

### 動作とアナログ

- 行ごとに **押している間**、**切り替え**、**一度だけ押す**、**連射**。ホイールと決まった距離のマウスの移動は、押し続けると、押したままのキーのように少し待ってから繰り返す。
- ボタンとして使うスティックとトリガーには **押したとみなす傾き**。傾きで動かす移動には **デッドゾーン** と **曲線**。
- 切り替えは画面を開くと戻る(設定で切れる)。窓のフォーカスが戻ると押し直す。

### プロファイルと配置

- プロファイルはいくつでも作れる。行から別のプロファイルへ、押している間・切り替え・完全に切り替え、のどれかで移れる。
- よくある配置から入力をまとめて読み込める:ゲームパッドの標準配置と、配置の分からないパッド向けの DirectInput の3つ(汎用、ロジクール型、ELECOM型)。
- 読むコントローラーは一覧で選ぶか、最初に見つかった物を使う。配置の分かるパッドはその配置で読み、どのメーカーでも同じ番号になる。分からないパッドは、ボタン・軸・ハットの番号で読む(本体や Windows と同じく 1 から数える)。

### 初期の割り当て

A ジャンプ、B 捨てる、X オフハンドと交換、Y インベントリ、LB / RB と十字キー左右 ホットバー(ホイール)、LT 使う、RT 攻撃、Back プレイヤー一覧、Start Esc、左スティック押し込み ダッシュ、右スティック押し込み スニーク、十字キー上 視点の切り替え、十字キー下 ブロック選択、左スティック 移動、右スティック 視点。

### マクロ機能(チートに当たる)

**連射** は人より速く押すので、全体の設定のスイッチ「マクロ機能を有効にする」(初期はオフ)の下にある。オフの間、連射の行は押している間として動く。多くのサーバーはこの種の機能を禁止している。先にそのサーバーのルールを確かめ、自分の責任で使うこと。
速い連射がどこまで効くかは、ゲームの tick レートやフレームレートによる。速くすると、うまく機能しない場合がある。

### 他の mod や道具

- 他の mod や外部ソフトでもコントローラーの操作を受けていると、同じ入力が二重に届く場合がある。
- Controlify と一緒に入れられるが、Controlify のマウスカーソルのモードがうまく動かない場合がある。

### 動作環境

- Minecraft 26.1〜26.3。版ごとに別のファイル:26.3 は `controller_mapper-<版>.jar`、26.2 は `+26.2`、26.1.x は `+26.1`。Fabric Loader 0.20.1 以降、Java 25。
- クライアントのみ。サーバーには何も要らない。
- Fabric API は不要。
- 任意:Mod Menu(mod の一覧から設定を開く)。

### ライセンス

MIT。
