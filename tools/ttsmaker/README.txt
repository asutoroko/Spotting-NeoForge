TTSMaker 少女音配音导出说明（共 92 条 × 3 语种 = 276 条）
==========================================================

操作步骤：
1. 打开 https://ttsmaker.cn/ 并登录。
2. 分别选择 中文 / 英语 / 日语，挑选你喜欢的【少女音】配音员。
3. 点击「高级设置」：
   - 段落停顿时间（Paragraph Pause）：设为 1000ms（1 秒，推荐 1000ms~1500ms）
   - 音频格式：推荐 WAV（无损，切分最干净），MP3 也可以
   - 语速：建议 1.0 ~ 1.08（略微利落更有战地索敌感）
4. 粘贴对应的文本文件进行转换并下载：
   - 如果所选配音员单次字数上限足够，直接粘贴整份文件（zh.txt / en.txt / ja.txt）；
   - 如果配音员单次上限较小（如 500 字），按顺序转换分卷文件（例如 zh_part1.txt、zh_part2.txt）。
5. 将下载好的音频放入目录：C:\IKU_entertainment\MINECRAFT\modDEV\Spotting-NeoForge\.work\ttsmaker
   命名方式（支持 .wav / .mp3 / .ogg / .m4a）：
   - 整份转换：zh.wav（或 zh.mp3）、en.wav、ja.wav
   - 分卷转换：zh_part1.wav、zh_part2.wav ...（英文/日文同理）
6. 放好后告诉我，或手动运行：py tools/split-ttsmaker.py

各语种字数统计：
- zh: 整份 zh.txt 共 695 字符（92 行）；另生成 2 份短分卷（zh_part1..2.txt，每卷 <= 450 字）
- en: 整份 en.txt 共 1613 字符（92 行）；另生成 4 份短分卷（en_part1..4.txt，每卷 <= 480 字）
- ja: 整份 ja.txt 共 891 字符（92 行）；另生成 2 份短分卷（ja_part1..2.txt，每卷 <= 480 字）
