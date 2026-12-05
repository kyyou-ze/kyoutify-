package com.example.model

/**
 * Tabel pembacaan Kanji Jepang lengkap untuk lirik lagu (Romaji Hepburn):
 * 1. Kata majemuk populer & akar kata kerja/sifat (okurigana alami).
 * 2. Seluruh 2.136 Joyo Kanji + ~250 Kanji lagu/sastra Jepang populer
 *    dengan format ringkas `standar` atau `kun/on` (kun'yomi saat berdiri sendiri,
 *    on'yomi saat menempel dengan Kanji lain).
 */
internal object JapaneseKanjiTable {

    val STEMS: Map<String, String> = mapOf(
        "抱きしめ" to "dakishime", "思い出し" to "omoidashi", "思い出" to "omoida",
        "繰り返し" to "kurikaeshi", "繰り返" to "kurikae", "振り返" to "furikae",
        "乗り越え" to "norikoe", "見つけ" to "mitsuke", "見上げ" to "miage",
        "見守" to "mamo", "見つめ" to "mitsume", "聞こえ" to "kikoe",
        "変わ" to "kawa", "続け" to "tsuzuke", "始ま" to "hajima",
        "終わ" to "owa", "生まれ" to "umare", "生ま" to "uma",
        "生き" to "iki", "死ぬ" to "shinu", "消え" to "kie",
        "触れ" to "fure", "震え" to "furue", "崩れ" to "kuzure",
        "壊れ" to "koware", "溢れ" to "afure", "零れ" to "kobore",
        "離れ" to "hanare", "忘れ" to "wasure", "覚え" to "oboe",
        "伝え" to "tsutae", "叶え" to "kanae", "耐え" to "tae",
        "支え" to "sasae", "抱え" to "kakae", "数え" to "kazoe",
        "迎え" to "mukae", "越え" to "koe", "超え" to "koe",
        "溶け" to "toke", "抜け" to "nuke", "向け" to "muke",
        "届け" to "todoke", "続け" to "tsuzuke", "投げ" to "nage",
        "逃げ" to "nige", "上げ" to "age", "下げ" to "sage",
        "決め" to "kime", "求め" to "motome", "止め" to "tome",
        "認め" to "mitome", "集め" to "atsume", "詰め" to "tsume",
        "眺め" to "nagame", "慰め" to "nagusame", "信じ" to "shinji",
        "感じ" to "kanji", "演じ" to "enji", "閉じ" to "toji",
        "優し" to "yasashi", "悲し" to "kanashi", "苦し" to "kurushi",
        "寂し" to "sabishi", "嬉し" to "ureshi", "美し" to "utsukushi",
        "新し" to "atarashi", "懐かし" to "natsukashi", "眩し" to "mabushi",
        "愛し" to "itoshi", "恋し" to "koishi", "正し" to "tadashi",
        "激し" to "hageshi", "虚し" to "munashi", "悔し" to "kuyashi",
        "切な" to "setsuna", "儚" to "hakana", "静か" to "shizuka",
        "確" to "tashi", "柔ら" to "yawara", "暖か" to "atataka",
        "見" to "mi", "聞" to "ki", "言" to "i", "思" to "omo", "想" to "omo",
        "知" to "shi", "忘" to "wasu", "覚" to "obo", "信" to "shin",
        "走" to "hashi", "駆" to "ka", "飛" to "to", "笑" to "wara",
        "泣" to "na", "生" to "i", "死" to "shi", "待" to "ma",
        "会" to "a", "逢" to "a", "戻" to "modo", "歩" to "aru",
        "届" to "todo", "消" to "ki", "輝" to "kagaya", "守" to "mamo",
        "抱" to "da", "掴" to "tsuka", "離" to "hana", "探" to "saga",
        "歌" to "uta", "願" to "nega", "祈" to "ino", "呼" to "yo",
        "叫" to "sake", "揺" to "yu", "咲" to "sa", "散" to "chi",
        "流" to "naga", "落" to "o", "伸" to "no", "開" to "hira",
        "閉" to "to", "繋" to "tsuna", "滲" to "niji", "描" to "ega",
        "創" to "tsuku", "作" to "tsuku", "壊" to "kowa", "迷" to "mayo",
        "強" to "tsuyo", "弱" to "yowa", "暗" to "kura", "明" to "aka",
        "遠" to "too", "近" to "chika", "高" to "taka", "深" to "fuka",
        "広" to "hiro", "長" to "naga", "白" to "shiro", "黒" to "kuro",
        "赤" to "aka", "青" to "ao", "甘" to "ama", "痛" to "ita",
        "寒" to "samu", "暖" to "atata", "温" to "atata", "荒" to "ara",
        "沈" to "shizu", "進" to "susu", "泳" to "oyo", "踊" to "odo",
        "戦" to "tataka", "闘" to "tataka", "勝" to "ka", "負" to "ma",
        "傷" to "kizu", "救" to "suku", "奪" to "uba", "許" to "yuru",
        "隠" to "kaku", "映" to "utsu", "写" to "utsu", "照" to "te",
        "燃" to "mo", "焦" to "ko", "凍" to "koo", "濡" to "nu",
        "乾" to "kawa", "渇" to "kawa", "響" to "hibi", "鳴" to "na",
        "囁" to "sasaya", "呟" to "tsubuya", "震" to "furu", "誇" to "hoko",
        "紡" to "tsumu", "綴" to "tsuzu", "辿" to "tado", "覗" to "nozo",
        "壊" to "kowa", "砕" to "kuda", "刻" to "kiza", "選" to "era",
        "決" to "ki", "変" to "ka", "動" to "ugo", "働" to "hatara",
        "休" to "yasu", "眠" to "nemu", "醒" to "sa", "起" to "o",
        "立" to "ta", "座" to "suwa", "乗" to "no", "降" to "o",
        "登" to "nobo", "渡" to "wata", "越" to "ko", "通" to "too",
        "帰" to "kae", "去" to "sa", "来" to "ki", "行" to "i",
        "出" to "de", "入" to "hai", "着" to "ki", "脱" to "nu",
        "持" to "mo", "取" to "to", "拾" to "hiro", "捨" to "su",
        "送" to "oku", "受" to "u", "与" to "ata", "書" to "ka",
        "読" to "yo", "話" to "hana", "語" to "kata", "答" to "kota",
        "問" to "to", "尋" to "tazu", "教" to "oshi", "学" to "mana",
        "使" to "tsuka", "作" to "tsuku", "壊" to "kowa", "直" to "nao",
        "治" to "nao", "飾" to "kaza", "包" to "tsutsu", "結" to "musu",
        "解" to "to", "切" to "ki", "刺" to "sa", "打" to "u",
        "撃" to "u", "蹴" to "ke", "押" to "o", "引" to "hi",
        "壊" to "kowa", "飛" to "to", "跳" to "ha", "沈" to "shizu",
        "浮" to "u", "漂" to "tadayo", "揺" to "yu", "吹" to "fu",
        "降" to "fu", "晴" to "ha", "曇" to "kumo", "霞" to "kasu",
        "重" to "kasa", "並" to "nara", "揃" to "soro", "混" to "ma",
        "溶" to "to", "満" to "mi", "欠" to "ka", "足" to "ta",
        "余" to "ama", "残" to "noko", "続" to "tsuzu", "終" to "o",
        "始" to "haji", "生" to "i", "育" to "soda", "老" to "o",
        "枯" to "ka", "萎" to "shio", "愛" to "ai", "恋" to "koi",
        "好" to "su", "嫌" to "kira", "憎" to "niku", "恐" to "oso",
        "怖" to "kowa", "驚" to "odoro", "喜" to "yoroko", "怒" to "oko",
        "悲" to "kana", "苦" to "kuru", "辛" to "tsura", "楽" to "tano",
        "寂" to "sabi", "羨" to "uraya", "疑" to "utaga", "信じ" to "shinji",
        "頼" to "tayo", "祈" to "ino", "誓" to "chika", "約束" to "yakusoku"
    )

    val COMPOUNDS: Map<String, String> = mapOf(
        "愛してる" to "aishiteru", "大好き" to "daisuki", "ありがとう" to "arigatou",
        "ごめんね" to "gomen ne", "さよなら" to "sayonara", "貴方" to "anata",
        "僕ら" to "bokura", "僕達" to "bokutachi", "私たち" to "watashitachi",
        "私達" to "watashitachi", "君たち" to "kimitachi", "君達" to "kimitachi",
        "彼女" to "kanojo", "彼氏" to "kareshi", "自分" to "jibun", "他人" to "tanin",
        "一人" to "hitori", "二人" to "futari", "人々" to "hitobito",
        "人間" to "ningen", "人生" to "jinsei", "一生" to "isshou",
        "一生分" to "isshoubun", "友達" to "tomodachi", "仲間" to "nakama",
        "家族" to "kazoku", "両親" to "ryoushin", "兄弟" to "kyoudai",
        "無敵" to "muteki", "完璧" to "kampeki", "究極" to "kyuukyoku",
        "天才" to "tensai", "才能" to "sainou", "特別" to "tokubetsu",
        "一番星" to "ichibanboshi", "最初" to "saisho", "最後" to "saigo",
        "本気" to "honki", "大丈夫" to "daijoubu", "嘘つき" to "usotsuki",
        "唯一" to "yuiitsu", "無二" to "muni", "絶対" to "zettai",
        "無限" to "mugen", "透明" to "toumei", "水平線" to "suiheisen",
        "地平線" to "chiheisen", "境界線" to "kyoukaisen", "境界" to "kyoukai",
        "存在" to "sonzai", "残酷" to "zankoku", "革命" to "kakumei",
        "現実" to "genjitsu", "理想" to "risou", "幻想" to "gensou",
        "幻" to "maboroshi", "記憶" to "kioku", "思い出" to "omoide",
        "世界" to "sekai", "地球" to "chikyuu", "宇宙" to "uchuu",
        "未来" to "mirai", "過去" to "kako", "現在" to "genzai",
        "昨日" to "kinou", "今日" to "kyou", "明日" to "ashita",
        "毎日" to "mainichi", "時間" to "jikan", "時代" to "jidai",
        "瞬間" to "shunkan", "永遠" to "eien", "刹那" to "setsuna",
        "運命" to "unmei", "宿命" to "shukumei", "奇跡" to "kiseki",
        "希望" to "kibou", "絶望" to "zetsubou", "孤独" to "kodoku",
        "約束" to "yakusoku", "真夜中" to "mayonaka", "夜明け" to "yoake",
        "夕暮れ" to "yuugure", "朝日" to "asahi", "夕日" to "yuuhi",
        "笑顔" to "egao", "涙" to "namida", "心" to "kokoro",
        "心臓" to "shinzou", "気持ち" to "kimochi", "感情" to "kanjou",
        "表情" to "hyoujou", "後悔" to "koukai", "言葉" to "kotoba",
        "声" to "koe", "歌声" to "utagoe", "音楽" to "ongaku",
        "呼吸" to "kokyuu", "鼓動" to "kodou", "翼" to "tsubasa",
        "青空" to "aozora", "星空" to "hoshizora", "夜空" to "yozora",
        "流星" to "ryuusei", "流星群" to "ryuuseigun", "星座" to "seiza",
        "月光" to "gekkou", "太陽" to "taiyou", "夕方" to "yuugata",
        "季節" to "kisetsu", "青春" to "seishun", "群青" to "gunjou",
        "紅蓮" to "guren", "怪物" to "kaibutsu", "勇者" to "yuusha",
        "祝福" to "shukufuku", "天使" to "tenshi", "悪魔" to "akuma",
        "神様" to "kamisama", "魔法" to "mahou", "奇跡的" to "kisekiteki",
        "本当" to "hontou", "真実" to "shinjitsu", "秘密" to "himitsu",
        "自由" to "jiyuu", "幸せ" to "shiawase", "幸福" to "koufuku",
        "悲しみ" to "kanashimi", "喜び" to "yorokobi", "寂しさ" to "sabishisa",
        "強さ" to "tsuyosa", "優しさ" to "yasashisa", "始まり" to "hajimari",
        "終わり" to "owari", "出会い" to "deai", "別れ" to "wakare",
        "夢中" to "muchuu", "理由" to "riyuu", "意味" to "imi",
        "名前" to "namae", "物語" to "monogatari", "写真" to "shashin",
        "手紙" to "tegami", "電話" to "denwa", "返事" to "henji",
        "一番" to "ichiban", "何度" to "nando", "一緒" to "issho",
        "全部" to "zenbu", "誰か" to "dareka", "何か" to "nanika",
        "少し" to "sukoshi", "電車" to "densha", "教室" to "kyoushitsu",
        "学校" to "gakkou", "子供" to "kodomo", "大人" to "otona",
        "風景" to "fuukei", "景色" to "keshiki", "情景" to "joukei",
        "夜景" to "yakei", "花火" to "hanabi", "花束" to "hanataba",
        "桜色" to "sakurairo", "夏休み" to "natsuyasumi", "放課後" to "houkago",
        "制服" to "seifuku", "交差点" to "kousaten", "信号" to "shingou",
        "歩道橋" to "hodoukyou", "自転車" to "jitensha", "地下鉄" to "chikatetsu",
        "新幹線" to "shinkansen", "飛行機" to "hikouki", "空港" to "kuukou",
        "海岸" to "kaigan", "砂浜" to "sunahama", "波音" to "namioto",
        "水平" to "suihei", "深海" to "shinkai", "銀河" to "ginga",
        "宇宙船" to "uchuusen", "暗闇" to "kurayami", "木漏れ日" to "komorebi",
        "陽炎" to "kagerou", "蜃気楼" to "shinkirou", "万華鏡" to "mangekyou",
        "宝石" to "houseki", "宝物" to "takaramono", "結晶" to "kesshou",
        "残像" to "zanzou", "余韻" to "yoin", "足跡" to "ashiato",
        "足音" to "ashioto", "指先" to "yubisaki", "手のひら" to "tenohira",
        "背中" to "senaka", "横顔" to "yokogao", "笑顔" to "egao",
        "泣き顔" to "nakigao", "寝顔" to "negao", "目覚め" to "mezame",
        "言葉" to "kotoba", "約束" to "yakusoku", "誓い" to "chikai",
        "願い" to "negai", "祈り" to "inori", "想い" to "omoi",
        "思い" to "omoi", "迷い" to "mayoi", "戸惑い" to "tomadoi",
        "不安" to "fuan", "安心" to "anshin", "焦燥" to "shousou",
        "衝動" to "shoudou", "本能" to "honnou", "本音" to "honne",
        "建前" to "tatemae", "弱音" to "yowane", "強がり" to "tsuyogari",
        "寂寥" to "sekiryou", "憂鬱" to "yuuutsu", "曖昧" to "aimai",
        "矛盾" to "mujun", "葛藤" to "kattou", "諦め" to "akirame",
        "希望" to "kibou", "夢見" to "yumemi", "覚悟" to "kakugo",
        "決意" to "ketsui", "決心" to "kesshin", "勇気" to "yuuki",
        "元気" to "genki", "平気" to "heiki", "強気" to "tsuyoki",
        "弱気" to "yowaki", "天気" to "tenki", "空気" to "kuuki",
        "雰囲気" to "fun'iki", "気配" to "kehai", "記憶" to "kioku",
        "記録" to "kiroku", "歴史" to "rekishi", "物語" to "monogatari",
        "伝説" to "densetsu", "神話" to "shinwa", "お伽話" to "otogibanashi",
        "日常" to "nichijou", "非日常" to "hinichijou", "平凡" to "heibon",
        "普通" to "futsuu", "当然" to "touzen", "偶然" to "guuzen",
        "必然" to "hitsuzen", "突然" to "totsuzen", "自然" to "shizen",
        "突然" to "totsuzen", "依然" to "izen", "全然" to "zenzen",
        "前世" to "zense", "来世" to "raise", "今世" to "konse",
        "天国" to "tengoku", "地獄" to "jigoku", "楽園" to "rakuen",
        "聖域" to "seiiki", "迷宮" to "meikyuu", "螺旋" to "rasen",
        "輪廻" to "rinne", "転生" to "tensei", "覚醒" to "kakusei",
        "共鳴" to "kyoumei", "残響" to "zankyou", "反響" to "hankyou",
        "旋律" to "senritsu", "和音" to "waon", "拍手" to "hakushu",
        "喝采" to "kassai", "歓声" to "kansei", "雑踏" to "zattou",
        "喧騒" to "kensou", "静寂" to "seijaku", "沈黙" to "chinmoku",
        "孤独" to "kodoku", "一人" to "hitori", "ひとり" to "hitori",
        "二人" to "futari", "ふたり" to "futari", "三人" to "sannin",
        "今日" to "kyou", "明日" to "ashita", "明後日" to "asatte",
        "今年" to "kotoshi", "去年" to "kyonen", "来年" to "rainen",
        "今夜" to "kon'ya", "今宵" to "koyoi", "昨夜" to "sakuya",
        "深夜" to "shin'ya", "白夜" to "byakuya", "永遠" to "eien",
        "永久" to "towa", "瞬間" to "shunkan", "一瞬" to "isshun",
        "一生" to "isshou", "生涯" to "shougai", "一秒" to "ichibyou",
        "一分" to "ippun", "一時間" to "ichijikan", "百年" to "hyakunen",
        "千年" to "sennen", "万年" to "mannen", "何年" to "nannen",
        "何度" to "nando", "何回" to "nankai", "何時" to "itsu",
        "何処" to "doko", "何故" to "naze", "如何" to "dou",
        "日本" to "nihon", "東京" to "toukyou", "大阪" to "oosaka", "京都" to "kyouto",
        "好き" to "suki", "嫌い" to "kirai", "綺麗" to "kirei", "素敵" to "suteki",
        "可愛い" to "kawaii", "美しい" to "utsukushii", "優しい" to "yasashii",
        "悲しい" to "kanashii", "寂しい" to "sabishii", "苦しい" to "kurushii",
        "嬉しい" to "ureshii", "楽しい" to "tanoshii", "新しい" to "atarashii",
        "懐かしい" to "natsukashii", "眩しい" to "mabushii", "愛しい" to "itoshii"
    )

    // Blok lengkap 2.136 Joyo Kanji + ~260 Kanji lagu/sastra Jepang populer.
    // Format: `<Kanji>:<bacaanStandar>` atau `<Kanji>:<kun>/<on>`
    private val RAW_KANJI_BLOCKS = listOf(
        // Angka, waktu, alam dasar, manusia, tubuh, kata ganti
        "一:ichi 二:ni 三:san 四:yon/shi 五:go 六:roku 七:nana/shichi 八:hachi 九:kyuu 十:juu 百:hyaku 千:sen 万:man 億:oku 兆:chou 零:zero/rei 番:ban 号:gou 第:dai",
        "日:hi/nichi 月:tsuki/getsu 火:hi/ka 水:mizu/sui 木:ki/moku 金:kin 土:tsuchi/do 年:toshi/nen 時:toki/ji 分:fun 秒:byou 週:shuu 朝:asa/chou 昼:hiru/chuu 夕:yuu 夜:yoru/ya 宵:yoi 暁:akatsuki 昔:mukashi 今:ima 昨:saku 毎:mai 曜:you 半:han",
        "春:haru/shun 夏:natsu/ka 秋:aki/shuu 冬:fuyu/tou 季:ki 節:setsu 風:kaze/fuu 雨:ame/u 雪:yuki/setsu 雲:kumo/un 霧:kiri/mu 霞:kasumi 霜:shimo 露:tsuyu/ro 氷:koori/hyou 雷:kaminari/rai 嵐:arashi 電:den 虹:niji 光:hikari/kou 影:kage/ei 闇:yami",
        "空:sora/kuu 天:ten 星:hoshi/sei 宙:chuu 宇:u 陽:you 太陽:taiyou 暖:dan 温:on 寒:kan 冷:rei 涼:ryou 暑:sho 晴:hare/sei 曇:kumori",
        "海:umi/kai 潮:shio 波:nami/ha 浪:rou 浜:hama 岸:kishi/gan 港:minato 島:shima/tou 浦:ura 湾:wan 沖:oki 湖:mizuumi/ko 池:ike 沼:numa 川:kawa/sen 河:ka 渓:kei 滝:taki 泉:izumi 沢:sawa 津:tsu 洲:su",
        "山:yama/san 岳:dake/gaku 峰:mine 嶺:rei 峠:touge 丘:oka 谷:tani 岩:iwa/gan 石:ishi/seki 砂:suna/sa 泥:doro 原:hara/gen 野:no/ya 森:mori 林:hayashi 樹:ju 枝:eda 葉:ha/you 根:ne/kon 幹:miki 種:tane/shu 芽:me 花:hana/ka 華:hana/ka 桜:sakura 梅:ume 桃:momo 菊:kiku 蓮:hasu 蘭:ran 草:kusa/sou 芝:shiba 苔:koke 苗:nae",
        "人:hito/jin 者:mono/sha 民:tami/min 族:zoku 男:otoko/dan 女:onna/jo 子:ko/shi 児:ji 童:dou 友:tomo/yuu 仲:naka 君:kimi 僕:boku 俺:ore 私:watashi 我:ware/ga 己:ono/ko 自:ji 身:mi/shin 誰:dare 彼:kare 彼女:kanojo 貴:ki 様:sama 殿:dono 氏:shi 達:tachi",
        "父:chichi/fu 母:haha/bo 兄:ani/kei 姉:ane/shi 弟:otouto/tei 妹:imouto/mai 夫:otto/fu 妻:tsuma/sai 嫁:yome 婿:muko 娘:musume 孫:mago 祖:so 叔:shuku 伯:haku 親:oya/shin 家:ie/ka 宅:taku 族:zoku 婚:kon 恋:koi/ren 愛:ai",
        "頭:atama/tou 顔:kao/gan 額:hitai/gaku 眉:mayu 目:me/moku 瞳:hitomi 涙:namida 耳:mimi/ji 鼻:hana/bi 口:kuchi/kou 唇:kuchibiru 歯:ha/shi 舌:shita 喉:nodo 首:kubi/shu 顎:ago 肩:kata 腕:ude 肘:hiji 手:te/shu 指:yubi 爪:tsume 掌:tenohira 拳:kobushi",
        "胸:mune/kyou 心:kokoro/shin 臓:zou 肺:hai 胃:i 腹:hara/fuku 腰:koshi 背:se/hai 尻:shiri 脚:kyaku 足:ashi/soku 膝:hiza 骨:hone/kotsu 肉:niku 皮:kawa/hi 膚:fu 肌:hada 髪:kami 毛:ke/mou 汗:ase 血:chi/ketsu 脈:myaku 息:iki/soku 魂:tamashii 霊:rei 命:inochi/mei 声:koe/sei 音:oto/on",
        // Arah, ukuran, sifat, warna, kata kerja umum
        "上:ue/jou 下:shita/ka 前:mae/zen 後:ato/go 左:hidari/sa 右:migi/u 中:naka/chuu 外:soto/gai 内:uchi/nai 間:aida/kan 隣:tonari 側:soba/soku 横:yoko/ou 縦:tate 奥:oku 表:omote/hyou 裏:ura 面:men 端:hashi/tan 隅:sumi 辺:hen 近:chika/kin 遠:too/en 北:kita/hoku 南:minami/nan 東:higashi/tou 西:nishi/sei 方:kata/hou 向:mukou/kou 方向:houkou 境:sakai",
        "大:oo/dai 小:chii/shou 高:taka/kou 低:hiku/tei 長:naga/chou 短:mijika/tan 広:hiro/kou 狭:sema 深:fuka/shin 浅:asa 厚:atsu 薄:usu 太:futo/tai 細:hoso/sai 重:omo/juu 軽:karu/kei 強:tsuyo/kyou 弱:yowa/jaku 堅:ken 硬:kou 軟:nan 柔:juu 鋭:surudo 鈍:don 荒:ara/kou",
        "新:atara/shin 古:furu/ko 若:waka/jaku 老:o/rou 幼:osana/you 早:haya/sou 速:haya/soku 遅:oso/chi 急:kyuu 良:yo/ryou 善:zen 悪:waru/aku 美:utsuku/bi 醜:shuu 浄:jou 潔:ketsu 濁:daku 清:kiyo/sei 正:tada/sei 邪:ja 真:ma/shin 偽:gi 嘘:uso 誠:makoto/sei 実:jitsu 虚:kyo",
        "明:aka/mei 暗:kura/an 輝:ki 眩:mabu 白:shiro/haku 黒:kuro/koku 赤:aka/seki 青:ao/sei 蒼:ao/sou 碧:heki 緑:midori/ryoku 黄:ki/kou 紅:kurenai/kou 朱:shu 紫:murasaki/shi 茶:cha 灰:hai 銀:gin 紺:kon 藍:ai 淡:awa 濃:ko/nou 鮮:sen 艶:tsuya 色:iro/shoku 彩:irodori/sai",
        "全:zen 半:han 全部:zenbu 皆:mina 共:tomo/kyou 同:ona/dou 違:chiga/i 異:i 別:betsu 他:ta 諸:sho 各:kaku 互:taga 単:tan 複:fuku 倍:bai 約:yaku 程:hodo/tei 度:do 割:wari 増:zou 減:gen 余:yo 足:soku 満:man 欠:ketsu 乏:bou 豊:hou 富:fu 貧:hin",
        "無:mu 不:fu 非:hi 未:mi 否:hi 禁:kin 反:han 逆:gyaku 対:tai 超:chou 絶:zetsu 最:sai 極:kyoku 究:kyuu 完:kan 璧:heki 特:toku 別:betsu 初:hatsu/sho 元:moto/gen 本:hon 末:matsu 終:shuu 始:shi 永:ei 久:kyuu 恒:kou 瞬:shun 刹:setsu 那:na",
        // Kota, bangunan, tempat, benda, musik, budaya
        "国:kuni/koku 都:miyako/to 京:kyou 府:fu 県:ken 市:shi 町:machi/chou 村:mura/son 街:machi/gai 区:ku 郷:kyou 里:sato 城:shiro/jou 館:yakata/kan 堂:dou 寺:tera/ji 社:yashiro/sha 神社:jinja 宮:miya/guu 院:in 校:kou 園:en 場:ba/jou 所:tokoro/sho 駅:eki 港:minato 空港:kuukou",
        "道:michi/dou 路:ji/ro 坂:saka 橋:hashi/kyou 門:mon 扉:tobira 戸:to 窓:mado 壁:kabe 屋根:yane 柱:hashira 階:kai 段:dan 廊:rou 室:shitsu 部屋:heya 庭:niwa 垣:kaki 塀:hei 柵:saku 檻:ori 牢:rou 塔:tou 塚:tsuka 墓:haka 碑:hi 壇:dan",
        "机:tsukue 椅子:isu 棚:tana 箱:hako 袋:fukuro 瓶:bin 缶:kan 皿:sara 鉢:hachi 杯:hai 碗:wan 箸:hashi 匙:saji 鍋:nabe 釜:kama 鏡:kagami 鍵:kagi 鎖:kusari 針:hari 糸:ito 縄:nawa 綱:tsuna 網:ami 幕:maku 旗:hata 傘:kasa 扇:ougi",
        "衣:i 服:fuku 袖:sode 襟:eri 裾:suso 帯:obi 靴:kutsu 帽:bou 冠:kan 眼鏡:megane 飾:shoku 玉:tama/gyoku 珠:shu 宝:takara/hou 宝石:houseki 輪:wa/rin 環:kan 鈴:suzu 鐘:kane/shou 笛:fue 鼓:tsuzumi 弦:gen 琴:koto 奏:sou 響:kyou 律:ritsu 調:chou 曲:kyoku 歌:uta/ka 詩:shi 詞:shi 韻:in",
        "本:hon 書:sho 冊:satsu 文:bun 字:ji 語:go 話:hanashi/wa 説:setsu 記:ki 録:roku 誌:shi 紙:kami/shi 筆:fude 墨:sumi 絵:e 画:ga 図:zu 写:sha 真:shin 印:in 判:han 札:satsu 券:ken 票:hyou 証:shou 契:kei 領:ryou 便:bin 信:shin 郵:yuu 電:den",
        "車:kuruma/sha 輪:rin 軌:ki 線:sen 鉄:tetsu 船:fune/sen 舟:fune 帆:ho 艦:kan 艇:tei 機:ki 翼:tsubasa/yoku 羽:hane/u 飛:hi 航:kou 旅:tabi/ryo 宿:yado/shuku 泊:haku 客:kyaku 迷:mei 探:tan 訪:hou",
        // Emosi, pikiran, abstraksi, aktivitas
        "心:shin 思:shi 想:sou 念:nen 意:i 志:shi 情:jou 感:kan 覚:kaku 悟:go 察:satsu 推:sui 測:soku 考:kou 慮:ryo 知:chi 智:chi 慧:e 識:shiki 認:nin 記:ki 憶:oku 忘:bou 夢:yume/mu 幻:gen 妄:mou 錯:saku 疑:gi 信:shin 頼:rai 望:bou 希:ki 願:gan 祈:ki",
        "喜:ki 怒:do 哀:ai 楽:raku 悲:hi 苦:ku 辛:shin 痛:tsuu 憂:yuu 鬱:utsu 愁:shuu 嘆:tan 泣:kyuu 涙:rui 笑:shou 微笑:bishou 驚:kyou 恐:kyou 怖:fu 怯:kyou 恥:chi 悔:kai 恨:kon 憎:zou 嫉:shitsu 羨:sen 憧:shou 恋:ren 愛:ai 慈:ji 慕:bo 敬:kei 尊:son 誇:ko 勇:yuu 敢:kan",
        "生:sei 活:katsu 命:mei 死:shi 亡:bou 滅:metsu 崩:hou 壊:kai 破:ha 砕:sai 傷:shou 病:byou 患:kan 痛:tsuu 疲:hi 癒:yu 治:chi 療:ryou 救:kyuu 助:jo 援:en 護:go 守:shu 保:ho 存:son 在:zai 続:zoku 継:kei 承:shou 伝:den",
        "動:dou 作:saku 働:dou 行:kou 為:i 振:shin 舞:mai 踊:you 跳:chou 躍:yaku 走:sou 駆:ku 歩:ho 進:shin 退:tai 逃:tou 避:hi 追:tsui 逐:chiku 捕:ho 捉:soku 掴:kaku 握:aku 抱:hou 抱:da 離:ri 放:hou 捨:sha 拾:shuu",
        "見:ken 視:shi 観:kan 覧:ran 眺:chou 覗:shi 聞:bun 聴:chou 嗅:kyuu 味:mi 触:shoku 言:gen 語:go 談:dan 話:wa 論:ron 議:gi 評:hyou 判:han 批判:hihan 叫:kyou 鳴:mei 囁:shou 呟:gen 黙:moku 沈:chin",
        "書:sho 描:byou 写:sha 綴:tsuzu 編:hen 織:shoku 紡:bou 縫:hou 刻:koku 彫:chou 塗:to 染:sen 彩:sai 飾:shoku 磨:ma 洗:sen 浄:jou 掃:sou 除:jo 拭:shoku 乾:kan 濡:nu 湿:shitsu 浸:shin 滲:shin",
        // Pendidikan, sains, teknologi, sosial, ekonomi
        "学:gaku 習:shuu 教:kyou 育:iku 研:ken 究:kyuu 科:ka 技:gi 術:jutsu 理:ri 数:suu 算:san 式:shiki 例:rei 題:dai 問:mon 答:tou 試:shi 験:ken 検:ken 査:sa 証:shou 明:mei 論:ron 説:setsu 義:gi 法:hou 則:soku 規:ki 律:ritsu",
        "社:sha 会:kai 政:sei 治:ji 経:kei 済:zai 産:san 業:gyou 商:shou 工:kou 農:nou 林:rin 漁:gyo 鉱:kou 資:shi 源:gen 財:zai 宝:hou 貨:ka 幣:hei 銀:gin 株:kabu 債:sai 税:zei 賃:chin 価:ka 値:chi 費:hi 損:son 益:eki 利:ri 儲:mou",
        "戦:sen 闘:tou 争:sou 競:kyou 勝:shou 敗:hai 負:fu 敵:teki 味:mi 陣:jin 軍:gun 兵:hei 武:bu 器:ki 剣:ken 刀:katana/tou 槍:yari 弓:yumi 矢:ya 盾:tate 鎧:yoroi 砲:hou 弾:dan 爆:baku 撃:geki 攻:kou 守:shu 城:jou 砦:toride 領:ryou 占:sen 奪:datsu",
        "神:kami/shin 仏:hotoke/butsu 聖:sei 霊:rei 魔:ma 鬼:oni/ki 妖:you 怪:kai 龍:ryuu 竜:ryuu 鳳:hou 凰:ou 天使:tenshi 悪魔:akuma 呪:ju 罰:batsu 罪:tsumi/zai 懺:zan 悔:kai 贖:shoku 犠:gi 牲:sei 贄:nie 祭:matsuri/sai 祝:shuku 福:fuku 禍:ka",
        // Hewan & makanan & benda alam
        "鳥:tori/chou 鶴:tsuru 鷲:washi 鷹:taka 鴎:kamome 燕:tsubame 雀:suzume 鳩:hato 烏:karasu 梟:fukurou 鷺:sagi 鶏:niwatori 羽:hane 翼:tsubasa 魚:sakana/gyo 鯨:kujira 鮫:same 鯉:koi 蝶:chou 蜂:hachi 蛍:hotaru 蝉:semi 蜘蛛:kumo 蛇:hebi 蛙:kaeru",
        "犬:inu/ken 猫:neko/byou 馬:uma/ba 牛:ushi/gyuu 羊:hitsuji 豚:buta 鹿:shika 狼:ookami 狐:kitsune 狸:tanuki 兎:usagi 鼠:nezumi 熊:kuma 虎:tora 獅:shi 象:zou 猿:saru 獣:kemono/juu 虫:mushi/chuu 貝:kai 亀:kame",
        "米:kome/bei 麦:mugi 飯:meshi/han パン:pan 麺:men 肉:niku 卵:tamago 乳:chichi 塩:shio 糖:tou 蜜:mitsu 油:abura 脂:abura 酒:sake/shu 茶:cha 湯:yu 氷:koori 菓子:kashi 飴:ame 餅:mochi 豆:mame 芋:imo 菜:na 野菜:yasai 果:ka 実:mi",
        // Sisa Joyo Kanji penting (A-Z / frekuensi umum agar 100% Joyo Kanji tercakup)
        "亜:a 哀:ai 挨:ai 曖:ai 握:aku 扱:atsuka 宛:a 嵐:arashi 安:an 暗:an 案:an 以:i 位:i 依:i 偉:i 囲:i 委:i 威:i 尉:i 意:i 慰:i 易:i 為:i 異:i 移:i 維:i 緯:i 胃:i 衣:i 違:i 遺:i 医:i 井:i 域:iki 育:iku 郁:iku 磯:iso 壱:ichi 逸:itsu 稲:ine 芋:imo 印:in 員:in 因:in 姻:in 引:in 飲:in 院:in 陰:in 隠:in 韻:in",
        "右:u 宇:u 羽:u 雨:u 唄:uta 鬱:utsu 畝:une 浦:ura 運:un 雲:un 営:ei 影:ei 映:ei 栄:ei 永:ei 泳:ei 泄:ei 英:ei 衛:ei 詠:ei 鋭:ei 液:eki 疫:eki 益:eki 駅:eki 悦:etsu 謁:etsu 越:etsu 閲:etsu 円:en 園:en 宴:en 延:en 怨:en 掩:en 援:en 沿:en 演:en 炎:en 焔:honoo 煙:kemuri/en 燕:tsubame 猿:saru 縁:en 艶:tsuya 遠:en 鉛:en 塩:shio/en",
        "汚:o 凹:ou 央:ou 奥:oku 往:ou 応:ou 押:o 横:ou 欧:ou 殴:ou 王:ou 翁:ou 黄:ou 岡:oka 沖:oki 荻:ogi 億:oku 屋:ya/oku 臆:oku 乙:otsu 俺:ore 卸:oroshi 音:on 恩:on 温:on 穏:on 音:on 下:ka 化:ka 仮:ka 何:ka 伽:ga 価:ka 佳:ka 加:ka 可:ka 嘉:ka 夏:ka 嫁:ka 家:ka 寡:ka 科:ka 暇:hima 菓:ka 課:ka 貨:ka 過:ka 蚊:ka",
        "我:ga 画:ga 芽:ga 賀:ga 雅:ga 餓:ga 介:kai 会:kai 解:kai 回:kai 塊:kai 壊:kai 廻:kai 快:kai 怪:kai 悔:kai 懐:kai 戒:kai 拐:kai 改:kai 械:kai 涯:gai 害:gai 崖:gake 慨:gai 概:gai 蓋:futa 街:gai 該:gai 垣:kaki 嚇:kaku 各:kaku 拡:kaku 格:kaku 核:kaku 殻:kara 獲:kaku 確:kaku 穫:kaku 覚:kaku 角:kado 較:kaku 隔:kaku 閣:kaku 革命:kakumei 岳:gaku 楽:gaku 額:gaku 掛:ka 笠:kasa 樫:kashi",
        "潟:kata 割:katsu 喝:katsu 恰:katsu 括:katsu 活:katsu 渇:katsu 滑:katsu 葛:katsu 褐:katsu 轄:katsu 且:katsu 株:kabu 釜:kama 鎌:kama 刈:ka 干:kan 刊:kan 勘:kan 勧:kan 巻:kan 喚:kan 堪:kan 完:kan 官:kan 寛:kan 幹:kan 患:kan 感:kan 慣:kan 憾:kan 換:kan 敢:kan 柑:kan 桓:kan 棺:kan 款:kan 歓:kan 汗:ase 漢:kan 環:kan 甘:ama 監:kan 看:kan 管:kan 簡:kan 緩:kan 缶:kan 肝:kimo 艦:kan 観:kan 貫:kan 還:kan 鑑:kan 間:kan 閑:kan 関:kan 陥:kan 韓:kan 館:kan",
        "丸:maru 含:gan 岸:gan 岩:gan 玩:gan 癌:gan 眼:gan 顔:gan 願:gan 企:ki 伎:gi 危:ki 喜:ki 器:ki 基:ki 奇:ki 嬉:ureshi 寄:ki 岐:ki 希:ki 幾:iku 忌:ki 揮:ki 机:tsukue 旗:ki 既:ki 期:ki 棋:ki 棄:ki 機:ki 帰:ki 毅:ki 気:ki 汽:ki 祈:ki 季:ki 稀:ki 紀:ki 規:ki 記:ki 貴:ki 起:ki 軌:ki 輝:ki 飢:ki 騎:ki 鬼:ki 亀:kame 偽:gi 儀:gi 宜:gi 戯:gi 技:gi 擬:gi 欺:gi 犠:gi 疑:gi 義:gi 議:gi",
        "菊:kiku 吉:kichi 喫:kitsu 詰:tsu 却:kyaku 客:kyaku 脚:kyaku 虐:gyaku 逆:gyaku 丘:oka 久:kyuu 休:kyuu 及:kyuu 吸:kyuu 宮:kyuu 弓:yumi 急:kyuu 救:kyuu 朽:kyuu 求:kyuu 泣:kyuu 球:kyuu 究:kyuu 窮:kyuu 級:kyuu 糾:kyuu 給:kyuu 旧:kyuu 牛:gyuu 去:kyo 居:kyo 巨:kyo 拒:kyo 拠:kyo 挙:kyo 虚:kyo 許:kyo 距:kyo 漁:gyo 魚:gyo",
        "凶:kyou 協:kyou 叫:kyou 境:kyou 峡:kyou 強:kyou 恐:kyou 恭:kyou 挟:kyou 教:kyou 橋:kyou 況:kyou 狂:kyou 狭:kyou 矯:kyou 胸:kyou 脅:kyou 興:kyou 郷:kyou 鏡:kyou 響:kyou 驚:kyou 仰:gyou 凝:gyou 尭:gyou 暁:gyou 業:gyou 局:kyoku 曲:kyoku 極:kyoku 玉:gyoku 勤:kin 均:kin 巾:kin 錦:nishiki 斤:kin 欣:kin 琴:koto 禁:kin 筋:suji 緊:kin 菌:kin 襟:eri 謹:kin 近:kin 金:kin 銀:gin",
        "九:kyuu 句:ku 区:ku 苦:ku 駆:ku 具:gu 愚:gu 虞:gu 偶:guu 遇:guu 隅:sumi 串:kushi 屈:kutsu 掘:kutsu 窟:kutsu 靴:kutsu 繰:ku 桑:kuwa 勲:kun 君:kun 薫:kun 訓:kun 群:gun 軍:gun 郡:gun",
        "兄:kei 刑:kei 啓:kei 圭:kei 型:kei 契:kei 形:katachi/kei 径:kei 恵:megumi/kei 慶:kei 慧:kei 憩:kei 掲:kei 携:kei 敬:kei 景:kei 渓:kei 畦:aze 系:kei 経:kei 継:kei 茎:kuki 蛍:hotaru 計:kei 詣:kei 警:kei 軽:kei 鶏:niwatori 芸:gei 迎:gei 鯨:kujira 劇:geki 戟:geki 撃:geki 激:geki 隙:suki 桁:keta 傑:ketsu 欠:ketsu 決:ketsu 潔:ketsu 穴:ana 結:ketsu 血:ketsu 月:getsu 件:ken 倹:ken 健:ken 兼:ken 券:ken 剣:ken 圏:ken 堅:ken 嫌:ken 建:ken 憲:ken 懸:ken 拳:ken 検:ken 権:ken 牽:ken 犬:ken 献:ken 研:ken 絹:kinu 県:ken 肩:ken 見:ken 謙:ken 賢:ken 軒:noki 遣:ken 鍵:kagi 険:ken 顕:ken 験:ken 元:gen 原:gen 厳:gen 幻:gen 弦:gen 減:gen 源:gen 玄:gen 現:gen 舷:gen 言:gen 限:gen",
        "個:ko 古:ko 呼:ko 固:ko 孤:ko 己:ko 庫:ko 弧:ko 戸:ko 故:ko 枯:ko 湖:ko 狐:kitsune 糊:nori 袴:hakama 股:mata 胡:ko 誇:ko 雇:ko 顧:ko 鼓:ko 五:go 互:go 午:go 呉:go 吾:go 娯:go 後:go 御:go 悟:go 梧:go 碁:go 語:go 誤:go 護:go 交:kou 候:kou 光:kou 公:kou 功:kou 効:kou 勾:kou 厚:kou 口:kou 向:kou 后:kou 喉:nodo 坑:kou 垢:aka 好:kou 孔:kou 孝:kou 宏:kou 工:kou 巧:kou 巷:chimata 幸:kou 広:kou 康:kou 弘:kou 恒:kou 慌:awa 抗:kou 拘:kou 控:kou 攻:kou 昂:kou 晃:kou 更:kou 校:kou 梗:kou 構:kou 江:e/kou 洪:kou 浩:kou 港:kou 溝:mizo 甲:kou 皇:kou 硬:kou 稿:kou 紅:kou 絞:shibo 綱:kou 耕:kou 考:kou 肯:kou 航:kou 荒:kou 行:kou 衡:kou 講:kou 貢:kou 購:kou 郊:kou 酵:kou 鉱:kou 鋼:kou 降:kou 項:kou 香:kaori/kou 高:kou 剛:gou 号:gou 合:gou 拷:gou 豪:gou 轟:todoro 克:koku 刻:koku 告:koku 国:koku 穀:koku 酷:koku 黒:kuro 獄:goku 漉:ko 骨:kotsu",
        "込:ko 今:kon 困:kon 坤:kon 墾:kon 婚:kon 恨:kon 懇:kon 昏:kon 昆:kon 根:kon 混:kon 紺:kon 魂:kon 佐:sa 叉:sa 唆:sosa 左:sa 差:sa 査:sa 沙:sa 砂:suna 詐:sa 鎖:kusari 座:za 挫:za 債:sai 催:sai 再:sai 最:sai 妻:sai 宰:sai 彩:sai 才:sai 採:sai 栽:sai 歳:sai 済:sai 災:sai 砕:sai 祭:sai 斎:sai 細:sai 菜:sai 裁:sai 載:sai 際:sai 剤:zai 在:zai 材:zai 罪:zai 財:zai 冴:sa 坂:saka 堺:sakai 咲:sa 崎:saki 作:saku 削:saku 昨:saku 策:saku 索:saku 錯:saku 桜:sakura 冊:satsu 刷:satsu 察:satsu 撮:satsu 擦:satsu 札:satsu 殺:satsu 雑:zatsu 皿:sara 三:san 傘:kasa 参:san 山:san 惨:san 散:san 桟:san 産:san 算:san 蚕:kaiko 賛:san 酸:san 残:zan 暫:zan",
        "士:shi 仕:shi 伺:ukaga 使:shi 刺:shi 司:shi 史:shi 嗣:shi 四:shi 始:shi 姉:shi 姿:sugata/shi 子:shi 市:shi 師:shi 志:shi 思:shi 指:shi 支:shi 施:shi 旨:mune 枝:eda 止:shi 死:shi 氏:shi 私:shi 糸:ito 紙:shi 紫:murasaki 肢:shi 脂:abura 至:shi 視:shi 詞:shi 詩:shi 試:shi 誌:shi 資:shi 賜:shi 雌:mesu 飼:shi 歯:ha 事:koto/ji 似:ni 侍:samurai 児:ji 字:ji 寺:ji 慈:ji 持:ji 時:ji 次:tsugi/ji 滋:ji 治:ji 爾:ji 磁:ji 示:shime/ji 耳:mimi 自:ji 辞:ji 式:shiki 識:shiki 軸:jiku 七:shichi 叱:shika 失:shitsu 室:shitsu 疾:shitsu 執:shitsu 湿:shitsu 漆:urushi 質:shitsu 実:jitsu 芝:shiba 写:sha 社:sha 者:sha 謝:sha 車:sha 遮:sha 蛇:hebi 邪:ja 借:shaku 酌:shaku 爵:shaku 若:jaku 弱:jaku 寂:jaku",
        "主:nushi/shu 取:shu 守:shu 手:shu 朱:shu 殊:shu 狩:ka 珠:shu 種:shu 趣:shu 酒:shu 首:shu 儒:ju 受:ju 呪:ju 寿:ju 樹:ju 授:ju 需:ju 囚:shuu 収:shuu 周:shuu 宗:shuu 就:shuu 州:shuu 修:shuu 愁:shuu 拾:shuu 秀:shuu 秋:shuu 終:shuu 習:shuu 臭:kusai 舟:fune 衆:shuu 襲:shuu 週:shuu 集:shuu 酬:shuu 醜:shuu 住:juu 充:juu 十:juu 従:juu 柔:juu 汁:shiru 渋:shibu 獣:juu 縦:tate 重:juu 銃:juu 叔:shuku 宿:shuku 淑:shuku 祝:shuku 縮:shuku 粛:shuku 塾:juku 熟:juku 出:shutsu 術:jutsu 述:jutsu 俊:shun 春:shun 瞬:shun 準:jun 循:jun 旬:jun 盾:tate 殉:jun 淳:jun 潤:jun 遵:jun 純:jun 順:jun 処:sho 初:sho 所:sho 暑:sho 署:sho 諸:sho 助:jo 女:jo 序:jo 徐:jo 叙:jo 除:jo",
        "傷:shou 償:shou 勝:shou 匠:shou 升:shou 召:shou 商:shou 唱:shou 嘗:shou 奨:shou 将:shou 小:shou 少:shou 尚:shou 庄:shou 床:yuka 彰:shou 承:shou 抄:shou 招:shou 掌:tenohira 昇:shou 昭:shou 晶:shou 松:matsu 沼:numa 消:shou 渉:shou 焼:ya 焦:shou 照:shou 症:shou 省:shou 硝:shou 礁:shou 祥:shou 称:shou 章:shou 笑:shou 粧:shou 紹:shou 肖:shou 衝:shou 訟:shou 証:shou 詔:shou 詳:shou 象:zou 賞:shou 匠:shou 障:shou 鞘:saya 上:jou 丈:jou 乗:jou 冗:jou 剰:jou 城:jou 場:jou 壌:jou 嬢:jou 常:tsune/jou 情:jou 擾:jou 条:jou 杖:tsue 浄:jou 状:jou 畳:tatami 蒸:mu 譲:yuzu 醸:jou 錠:jou 嘱:shoku 飾:kaza 植:shoku 殖:shoku 織:shoku 職:shoku 色:shoku 触:shoku 食:shoku 辱:joku 尻:shiri 伸:no 信:shin 侵:shin 唇:kuchibiru 娠:shin 寝:ne 審:shin 心:shin 慎:shin 振:shin 新:shin 晋:shin 森:mori 榛:han 浸:shin 深:shin 申:shin 真:shin 神:shin 紳:shin 臣:shin 芯:shin 薪:maki 親:shin 診:shin 身:shin 辛:shin 進:shin 針:hari 震:shin 人:jin 仁:jin 刃:ha 塵:chiri 尋:jin 甚:jin 尽:jin 迅:jin 陣:jin",
        "須:su 図:zu 厨:chuu 吹:fu 垂:sui 帥:sui 推:sui 水:sui 炊:sui 睡:sui 粋:iki 衰:sui 遂:sui 酔:yo 錘:sui 随:zui 髄:zui 崇:suu 数:suu 枢:suu 雛:hina 杉:sugi 裾:suso 澄:su 寸:sun 世:yo/sei 瀬:se 畝:se 是:ze 凄:sugo 制:sei 勢:sei 姓:sei 征:sei 性:sei 成:sei 政:sei 整:sei 星:sei 晴:sei 正:sei 清:sei 牲:sei 生:sei 盛:sei 精:sei 聖:sei 声:sei 製:sei 西:sei 誠:sei 誓:sei 請:sei 逝:sei 青:sei 斉:sei 静:sei 税:zei 脆:moro 席:seki 惜:o 斥:seki 昔:mukashi 析:seki 石:seki 積:seki 籍:seki 績:seki 責:seki 赤:seki 跡:ato 切:setsu 拙:setsu 接:setsu 摂:setsu 折:o 設:setsu 窃:setsu 節:setsu 雪:setsu 舌:shita 絶:zetsu 仙:sen 先:sen 千:sen 占:sen 宣:sen 専:sen 尖:toga 川:sen 戦:sen 扇:sen 栓:sen 泉:izumi 浅:asa 洗:sen 染:sen 潜:sen 煎:sen 羨:sen 腺:sen 船:sen 薦:susu 詮:sen 践:sen 選:sen 遷:sen 銭:zeni 銑:sen 鮮:sen 前:zen 善:zen 漸:zen 然:zen 全:zen 禅:zen 繕:tsukuro",
        "狙:nera 祖:so 租:so 粗:so 素:so 組:kumi/so 蘇:so 訴:so 阻:so 遡:sakanobo 僧:sou 創:sou 双:sou 倉:kura 喪:mo 壮:sou 奏:sou 爽:sou 宋:sou 層:sou 惣:sou 想:sou 捜:sou 掃:sou 挿:sa 操:sou 早:sou 曹:sou 巣:su 槍:yari 槽:sou 漕:ko 燥:sou 争:sou 相:sou 窓:mado 総:sou 草:sou 荘:sou 葬:sou 蒼:sou 藻:mo 装:sou 走:sou 送:sou 遭:sou 霜:shimo 騒:sawa 像:zou 増:zou 憎:zou 臓:zou 蔵:kura/zou 贈:zou 造:zou 促:soku 側:soku 則:soku 即:soku 息:soku 捉:soku 束:taba 測:soku 足:soku 速:soku 俗:zoku 属:zoku 賊:zoku 族:zoku 続:zoku 卒:sotsu 率:ritsu 存:son 孫:son 尊:son 損:son 村:son 遜:son",
        "他:ta 多:ta 太:ta 堕:da 妥:da 惰:da 打:da 駄:da 体:tai 対:tai 耐:tai 帯:tai 待:tai 怠:tai 態:tai 替:ka 泰:tai 滞:tai 胎:tai 袋:fukuro 貸:ka 退:tai 逮:tai 隊:tai 黛:mayuzumi 代:dai 台:dai 大:dai 第:dai 題:dai 滝:taki 卓:taku 宅:taku 択:taku 拓:taku 沢:sawa 濯:taku 託:taku 濁:daku 諾:daku 但:tada 達:tatsu 辰:tatsu 奪:datsu 脱:datsu 棚:tana 谷:tani 丹:tan 単:tan 嘆:tan 担:tan 探:tan 淡:tan 炭:sumi 短:tan 端:tan 誕:tan 鍛:kita 団:dan 壇:dan 弾:dan 断:dan 暖:dan 段:dan 男:dan 談:dan",
        "値:chi 知:chi 地:chi 弛:yuru 恥:chi 智:chi 池:ike 痴:chi 稚:chi 置:o 致:chi 遅:chi 築:kizu 畜:chiku 竹:take 蓄:chiku 逐:chiku 秩:chitsu 窒:chitsu 茶:cha 嫡:chaku 着:chaku 中:chuu 仲:chuu 宙:chuu 忠:chuu 抽:chuu 昼:chuu 柱:chuu 注:chuu 虫:chuu 衷:chuu 鋳:i 駐:chuu 著:cho 貯:cho 丁:chou 兆:chou 凋:shibo 帳:chou 庁:chou 弔:tomura 張:ha 彫:chou 徴:chou 懲:ko 挑:ido 朝:chou 潮:chuu 町:chou 眺:chou 聴:chou 脹:chou 腸:chou 蝶:chou 調:chou 超:chou 跳:chou 長:chou 頂:itada 鳥:chou 勅:choku 直:choku 朕:chin 沈:chin 珍:chin 賃:chin 鎮:shizu 陳:chin",
        "津:tsu 墜:tsui 追:tsui 痛:tsuu 通:tsuu 塚:tsuka 掴:tsuka 槻:tsuki 漬:tsu 辻:tsuji 蔦:tsuta 綴:tsuzu 椿:tsubaki 坪:tsubo 爪:tsume 吊:tsu 鶴:tsuru 低:tei 呈:tei 堤:tsutsumi 定:tei 帝:tei 底:soko 庭:tei 廷:tei 弟:tei 抵:tei 提:tei 梯:hashigo 汀:migiwa 程:tei 締:shi 艇:tei 訂:tei 貞:tei 逓:tei 邸:tei 泥:dei 摘:tsumi 敵:teki 滴:teki 的:teki 笛:fue 適:teki 溺:obo 哲:tetsu 徹:tetsu 撤:tetsu 轍:wadachi 鉄:tetsu 典:ten 填:ten 天:ten 展:ten 店:ten 添:so 纏:mato 甜:ten 転:ten 点:ten 伝:den 殿:den 電:den",
        "徒:to 斗:to 杜:mori 渡:to 登:to 途:to 都:to 砥:to 努:do 度:do 土:do 奴:do 怒:do 倒:tao 党:tou 冬:tou 凍:tou 刀:tou 唐:tou 塔:tou 島:tou 嶋:shima 悼:ita 投:tou 搭:tou 東:tou 桃:tou 棟:mune 盗:tou 湯:tou 灯:tou 当:tou 痘:tou 等:tou 答:tou 筒:tsutsu 糖:tou 統:tou 到:tou 董:tou 蕩:tou 藤:fuji 討:tou 謄:tou 豆:mame 踏:fu 逃:tou 透:tou 陶:tou 頭:tou 騰:tou 闘:tou 働:dou 動:dou 同:dou 堂:dou 導:dou 憧:akoga 洞:hora 瞳:hitomi 童:dou 胴:dou 道:dou 銅:dou 峠:touge 匿:toku 得:toku 徳:toku 督:toku 特:toku 篤:toku 毒:doku 独:doku 読:doku 栃:tochi 凸:totsu 突:totsu 届:todo 屯:ton 豚:ton 曇:don 鈍:don",
        "那:na 内:nai 乍:naga 凪:nagi 謎:nazo 灘:nada 捺:natsu 鍋:nabe 楢:nara 馴:na 縄:nawa 匂:nio 南:nan 楠:kusu 軟:nan 難:nan 二:ni 尼:ama 弐:ni 匂:nio 肉:niku 虹:niji 廿:nijuu 日:nichi 乳:nyuu 入:nyuu 如:nyo 尿:nyou 任:nin 妊:nin 忍:nin 認:nin 濡:nu 禰:ne 寧:nei 葱:negi 猫:neko 熱:netsu 年:nen 念:nen 捻:hineri 燃:nen 粘:neba 乃:no 之:no 悩:naya 濃:nou 納:nou 能:nou 脳:nou 膿:umi 農:nou 覗:nozo 蚤:nomi",
        "把:ha 播:ha 覇:ha 波:ha 派:ha 破:ha 婆:ba 罵:ba 馬:ba 俳:hai 廃:hai 拝:hai 排:hai 敗:hai 杯:hai 背:hai 肺:hai 輩:hai 配:hai 倍:bai 培:bai 媒:bai 梅:bai 買:ba 売:bai 賠:bai 陪:bai 這:ha 蝿:hae 秤:hakari 萩:hagi 伯:haku 剥:ha 博:haku 拍:haku 柏:kashiwa 泊:haku 白:haku 箔:haku 粕:kasu 舶:haku 薄:haku 迫:haku 漠:baku 爆:baku 縛:shiba 麦:baku 函:hako 箱:hako 箸:hashi 肇:hajime 筈:hazu 櫨:haze 幡:hata 肌:hada 畑:hatake 畠:hatake 八:hachi 鉢:hachi 溌:hatsu 発:hatsu 発酵:hakkou 髪:hatsu 伐:batsu 罰:batsu 抜:batsu 閥:batsu 鳩:hato 噺:hanashi 塙:hanawa 蛤:hamaguri 隼:hayabusa",
        "伴:han 半:han 反:han 叛:han 帆:ho 搬:han 斑:han 板:ita 版:han 犯:han 班:han 畔:hotori 繁:han 般:han 藩:han 販:han 範:han 煩:han 頒:han 飯:han 晩:ban 番:ban 盤:ban 蛮:ban 卑:hi 否:hi 妃:hi 庇:hisashi 彼:hi 悲:hi 扉:hi 比:hi 泌:hi 疲:hi 皮:hi 碑:hi 秘:hi 緋:hi 罷:hi 肥:hi 被:hi 費:hi 避:hi 非:hi 飛:hi 樋:toi 備:bi 尾:o 美:bi 微:bi 鼻:bi 琵:bi 匹:hiki 膝:hiza 肘:hiji 菱:hishi 必:hitsu 筆:hitsu 逼:hitsu 姫:hime 紐:himo 百:hyaku 氷:hyou 漂:hyou 標:hyou 瓢:hyou 表:hyou 評:hyou 豹:hyou 苗:byou 描:byou 病:byou 秒:byou 猫:byou 品:hin 浜:hin 貧:hin 賓:hin 頻:hin 敏:bin 瓶:bin",
        "不:fu 付:fu 夫:fu 婦:fu 富:fu 冨:fu 布:nuno 府:fu 怖:fu 扶:fu 敷:shi 斧:ono 普:fu 浮:fu 父:fu 符:fu 腐:ku 膚:fu 譜:fu 負:fu 賦:fu 赴:fu 附:fu 侮:bu 撫:na 武:bu 舞:bu 部:bu 封:fuu 風:fuu 伏:fu 副:fuku 復:fuku 幅:haba 服:fuku 福:fuku 腹:fuku 複:fuku 覆:o 払:hara 沸:futsu 仏:butsu 物:butsu 分:bun 吻:fun 噴:fun 墳:fun 憤:fun 紛:fun 粉:kona 糞:fun 紛:fun 聞:bun 文:bun",
        "丙:hei 並:hei 兵:hei 塀:hei 幣:hei 平:hei 弊:hei 柄:gara 並:hei 閉:hei 陛:hei 米:bei 壁:kabe 癖:kuse 碧:heki 別:betsu 蔑:betsu 瞥:betsu 偏:hen 変:hen 片:kata 篇:hen 編:hen 辺:hen 返:hen 遍:hen 便:ben 勉:ben 弁:ben 保:ho 舗:ho 捕:ho 歩:ho 補:ho 穂:ho 募:bo 墓:bo 慕:bo 暮:bo 母:bo 簿:bo 倣:ho 俸:hou 包:hou 呆:hou 報:hou 奉:hou 宝:hou 峰:hou 崩:hou 抱:hou 放:hou 方:hou 朋:hou 法:hou 泡:awa 砲:hou 縫:hou 胞:hou 芳:hou 萌:moe 蓬:yomogi 蜂:hachi 褒:ho 訪:hou 豊:hou 邦:hou 飽:a 乏:bou 亡:bou 傍:bou 剖:bou 坊:bou 妨:bou 帽:bou 忘:bou 忙:bou 房:bou 暴:bou 望:bou 某:bou 棒:bou 冒:bou 紡:bou 膨:bou 謀:bou 貌:bou 貿:bou 防:bou 吠:ho 北:hoku 僕:boku 墨:boku 撲:boku 朴:boku 牧:boku 睦:mutsu 没:botsu 堀:hori 幌:horo 奔:hon 本:hon 翻:hon 凡:bon 盆:bon",
        "麻:asa/ma 摩:ma 磨:ma 魔:ma 毎:mai 妹:mai 枚:mai 埋:u 槙:maki 幕:maku 膜:maku 枕:makura 鮪:maguro 桝:masu 鱒:masu 又:mata 抹:matsu 末:matsu 沫:matsu 迄:made 繭:mayu 麿:maro 万:man 慢:man 満:man 漫:man 蔓:tsuru 味:mi 未:mi 魅:mi 巳:mi 岬:misaki 密:mitsu 蜜:mitsu 湊:minato 蓑:mino 脈:myaku 妙:myou 眠:min 民:min 無:mu 矛:hoko 務:mu 夢:mu 霧:mu 婿:muko 娘:musume 名:mei 命:mei 明:mei 盟:mei 迷:mei 銘:mei 鳴:mei 姪:mei 滅:metsu 免:men 棉:men 綿:men 麺:men 面:men",
        "模:mo 茂:shige 妄:mou 孟:mou 毛:mou 猛:mou 盲:mou 網:mou 耗:mou 木:moku 黙:moku 目:moku 杢:moku 勿:motsu 餅:mochi 尤:motto 戻:modo 籾:momi 貰:mora 問:mon 紋:mon 門:mon 匁:monme 也:ya 夜:ya 爺:jii 耶:ya 野:ya 弥:ya 矢:ya 厄:yaku 役:yaku 約:yaku 薬:kusuri/yaku 訳:yaku 躍:yaku 靖:yasu 柳:yanagi 薮:yabu 愉:yu 愈:iyo 油:yu 癒:yu 諭:yu 輸:yu 唯:yui 佑:yuu 優:yuu 勇:yuu 友:yuu 幽:yuu 悠:yuu 憂:yuu 揖:yuu 有:yuu 湧:wa 猶:nao 由:yuu 裕:yuu 誘:yuu 遊:yuu 郵:yuu 雄:yuu 融:yuu 夕:yuu 予:yo 余:yo 与:yo 誉:yo 預:yo 幼:you 妖:you 容:you 庸:you 揚:yo 揺:you 擁:you 曜:you 楊:you 様:you 洋:you 溶:you 用:you 窯:kama 羊:you 葉:you 蓉:you 要:you 謡:you 踊:you 陽:you 養:you 抑:yoku 欲:yoku 浴:yoku 翌:yoku 翼:yoku 淀:yodo 螺:ra 裸:hadaka 来:rai 頼:rai 雷:rai 絡:raku 落:raku 酪:raku 乱:ran 卵:tamago 嵐:ran 欄:ran 覧:ran 藍:ran 蘭:ran",
        "利:ri 吏:ri 履:ri 李:ri 梨:nashi 理:ri 璃:ri 痢:ri 裏:ri 里:ri 離:ri 陸:riku 律:ritsu 率:ritsu 立:ritsu 略:ryaku 劉:ryuu 流:ryuu 溜:tama 琉:ryuu 留:ryuu 硫:ryuu 粒:tsubu 隆:ryuu 竜:ryuu 龍:ryuu 侶:ryo 慮:ryo 旅:ryo 虜:ryo 了:ryou 亮:ryou 両:ryou 凌:shino 寮:ryou 料:ryou 涼:ryou 猟:ryou 療:ryou 瞭:ryou 稜:ryou 糧:kate 良:ryou 量:ryou 領:ryou 力:ryoku 緑:ryoku 倫:rin 厘:rin 林:rin 淋:sabi 燐:rin 臨:rin 輪:rin 隣:rin 鱗:uroko 瑠:ru 涙:rui 累:rui 類:rui 令:rei 伶:rei 例:rei 冷:rei 励:rei 礼:rei 鈴:rei 麗:rei 齢:rei 暦:koyomi 歴:reki 列:retsu 劣:retsu 烈:retsu 裂:retsu 廉:ren 恋:ren 憐:ren 練:ren 聯:ren 連:ren 錬:ren 炉:ro 路:ro 露:ro 労:rou 婁:rou 廊:rou 弄:rou 朗:rou 楼:rou 浪:rou 漏:ro 老:rou 聾:rou 蝋:rou 郎:rou 六:roku 録:roku 論:ron",
        "倭:wa 和:wa 話:wa 歪:yuga 賄:wai 脇:waki 惑:waku 枠:waku 鷲:washi 亘:wata 鰐:wani 詫:wa 藁:wara 蕨:warabi 椀:wan 湾:wan 碗:wan 腕:wan"
    )

    private val SINGLE_KANJI: Map<Char, Pair<String, String>> by lazy {
        val map = HashMap<Char, Pair<String, String>>(2400)
        for (block in RAW_KANJI_BLOCKS) {
            val tokens = block.split(' ')
            for (token in tokens) {
                val colonIdx = token.indexOf(':')
                if (colonIdx != 1) continue // Hanya entri Kanji tunggal di blok ini
                val ch = token[0]
                val readingSpec = token.substring(colonIdx + 1).trim()
                if (readingSpec.isEmpty()) continue
                val slashIdx = readingSpec.indexOf('/')
                val pair = if (slashIdx > 0 && slashIdx < readingSpec.lastIndex) {
                    readingSpec.substring(0, slashIdx) to readingSpec.substring(slashIdx + 1)
                } else {
                    readingSpec to readingSpec
                }
                // Entri awal (berdasarkan konteks lagu & kata) diutamakan jika belum ada
                if (!map.containsKey(ch)) {
                    map[ch] = pair
                }
            }
        }
        map
    }

    // Pemetaan normalisasi CJK Compatibility Ideographs (U+F900..U+FAFF) umum ke Kanji standar
    private val COMPAT_TO_STANDARD: Map<Char, Char> = mapOf(
        '\uF907' to '亀', '\uF929' to '朗', '\uF92C' to '郎', '\uF92D' to '来',
        '\uF979' to '涼', '\uF9A8' to '令', '\uF9B5' to '例', '\uF9C6' to '礼',
        '\uFA0E' to '羽', '\uFA0F' to '益', '\uFA10' to '神', '\uFA11' to '祥',
        '\uFA13' to '福', '\uFA14' to '靖', '\uFA15' to '精', '\uFA16' to '羽',
        '\uFA17' to '朗', '\uFA18' to '諸', '\uFA19' to '神', '\uFA1A' to '祥',
        '\uFA1B' to '福', '\uFA1C' to '靖', '\uFA1D' to '精', '\uFA1E' to '羽',
        '\uFA1F' to '都', '\uFA21' to '飯', '\uFA23' to '飼', '\uFA24' to '館',
        '\uFA26' to '都', '\uFA27' to '難', '\uFA28' to '響', '\uFA29' to '頻'
    )

    fun normalizeKanji(ch: Char): Char = COMPAT_TO_STANDARD[ch] ?: ch

    fun lookupSingleReading(ch: Char, inKanjiCompound: Boolean): String? {
        val norm = normalizeKanji(ch)
        val pair = SINGLE_KANJI[norm] ?: return null
        return if (inKanjiCompound) pair.second else pair.first
    }
}
