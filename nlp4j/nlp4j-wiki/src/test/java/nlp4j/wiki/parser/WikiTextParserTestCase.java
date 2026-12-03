package nlp4j.wiki.parser;

import junit.framework.TestCase;

public class WikiTextParserTestCase extends TestCase {

	public void testParse_001() throws Exception {

		WikiTextParser parser = new WikiTextParser();
		String wikiText = "{{出典の明記|date=2023-10}}\n" + "{{ActorActress\n| 芸名 = 財津 一郎\n| 出生地 = {{JPN}}・[[熊本県]][[熊本市]]\n"
				+ "| 血液型 = [[ABO式血液型|O型]]\n"
				+ "| 著名な家族 = <ref>{{Cite web|title=Foo|url=https://a.example?a=1}}</ref>\n}}\n"
				+ "'''財津 一郎'''は、[[日本]]の[[俳優]]。\n== 経歴 ==\n本文。";
		WikiDocument da = parser.parse(wikiText);

		System.err.println(da.toString());

		String firstSentence = new WikiLeadExtractor().extractFirstSentence(da);

		System.err.println(firstSentence);

	}

	public void testParse_002() throws Exception {

		WikiTextParser parser = new WikiTextParser();
		String wikiText = "{{DISPLAYTITLE:うみねこの{{font color|red|な}}く頃に}}\r\n" //
				+ "{{分割提案|うみねこのなく頃に〜Stage of the golden Witch〜|t=ノート:うみねこのなく頃に#分割提案（舞台）|date=2026年11月}}\r\n" //
				+ "{{Otheruses|07th Expansion制作によるビジュアルノベル、およびそのメディアミックス作品全般|このビジュアルノベルを原作としたアニメ|うみねこのなく頃に (アニメ)}}\r\n" //
				+ "{{Infobox animanga/Header\r\n" //
				+ "| タイトル =うみねこの{{font color|red|な}}く頃に<br/><span style=\"font-size:90%;\">''When They Cry 3 - 4''</span>\r\n" //
				+ "| ジャンル = {{Unbulleted list|[[ミステリー]]|[[ファンタジー]]|[[メタフィクション]]}}\r\n" //
				+ "}}\r\n" //
				+ "{{Infobox animanga/Game\r\n" //
				+ "| ゲームジャンル = [[サウンドノベル]]\r\n" //
				+ "| 対応機種 = [[Microsoft Windows|Windows]] [[Microsoft Windows 95|95]]/[[Microsoft Windows 98|98]]/[[Microsoft Windows Millennium Edition|Me]]/[[Microsoft Windows XP|XP]]<br/>（[[NEC]] [[PC-9800シリーズ|PC-98シリーズ]]除く）\r\n" //
				+ "| ゲームエンジン = [[NScripter]]\r\n" //
				+ "| 開発・発売元 = [[07th Expansion]]\r\n" //
				+ "| ディレクター = \r\n" //
				+ "| キャラクターデザイン = 竜騎士07\r\n" //
				+ "| シナリオ = 竜騎士07\r\n" //
				+ "| 音楽 = [[dai]]（音楽総監）\r\n" //
				+ "| プレイ人数 = 1人\r\n" //
				+ "}}\r\n" //
				+ "{{Infobox animanga/Game\r\n" //
				+ "| タイトル = 国際版\r\n" //
				+ "| ゲームジャンル = サウンドノベル\r\n" //
				+ "| 対応機種 = {{Unbulleted list|[[Windows XP]]以上|[[Mac OS]]}}\r\n" //
				+ "| ゲームエンジン = Ponscripter\r\n" //
				+ "| 開発元 = 07th Expansion\r\n" //
				+ "| 発売元 = [[MangaGamer]]\r\n" //
				+ "| キャラクターデザイン = 竜騎士07\r\n" //
				+ "| シナリオ = 竜騎士07\r\n" //
				+ "| プレイ人数 = 1人\r\n" //
				+ "| 発売日 = 出題編：2016年7月9日<br/>展開編：2017年11月18日\r\n" //
				+ "}}\r\n" //
				+ "|-\r\n" //
				+ "| colspan=\"2\" style=\"padding: 0;\"|\r\n" //
				+ "{| class=\"infobox bordered mw-collapsible innercollapse autocollapse\" style=\"width: 100%; margin: 0;\"\r\n" //
				+ "! colspan=\"2\" style=\"text-align: center; background-color: #ccf;\"|'''コンシューマー版'''\r\n" //
				+ "{{Infobox animanga/Game\r\n" //
				+ "| タイトル = うみねこのなく頃に 〜魔女と推理の輪舞曲〜\r\n" //
				+ "| ゲームジャンル = サウンドノベル\r\n" //
				+ "| 対応機種 = [[PlayStation 3]]\r\n" //
				+ "| ゲームエンジン =\r\n" //
				+ "| 開発元 = [[アルケミスト (企業)|アルケミスト]]\r\n" //
				+ "| 発売元 = [[加賀クリエイト]]\r\n" //
				+ "| 監督 =\r\n" //
				+ "| キャラクターデザイン = 江草天仁、FFC\r\n" //
				+ "| プレイ人数 = 1人\r\n" //
				+ "| 発売日 = 2010年12月16日\r\n" //
				+ "}}\r\n" //
				+ "{{Infobox animanga/Game\r\n" //
				+ "| タイトル = うみねこのなく頃に散 〜真実と幻想の夜想曲〜\r\n" //
				+ "| ゲームジャンル = サウンドノベル\r\n" //
				+ "| 対応機種 = PlayStation 3\r\n" //
				+ "| ゲームエンジン =\r\n" //
				+ "| 開発元 = アルケミスト\r\n" //
				+ "| 発売元 = 加賀クリエイト\r\n" //
				+ "| 監督 =\r\n" //
				+ "| キャラクターデザイン = 江草天仁、FFC\r\n" //
				+ "| プレイ人数 = 1人\r\n" //
				+ "| 発売日 = 2011年12月15日\r\n" //
				+ "}}\r\n" //
				+ "{{Infobox animanga/Game\r\n" //
				+ "| タイトル = うみねこのなく頃に Portable\r\n" //
				+ "| ゲームジャンル = サウンドノベル\r\n" //
				+ "| 対応機種 = [[PlayStation Portable]]\r\n" //
				+ "| ゲームエンジン =\r\n" //
				+ "| 開発元 = アルケミスト\r\n" //
				+ "| 発売元 = 加賀クリエイト\r\n" //
				+ "| 監督 =\r\n" //
				+ "| キャラクターデザイン = 江草天仁、FFC\r\n" //
				+ "| プレイ人数 = 1人\r\n" //
				+ "| 発売日 = 1：2011年10月20日<br />2：2011年11月17日\r\n" //
				+ "}}\r\n" //
				+ "|}\r\n" //
				+ "|-\r\n" //
				+ "| colspan=\"2\" style=\"padding: 0;\"|\r\n" //
				+ "{| class=\"infobox bordered mw-collapsible innercollapse autocollapse\" style=\"width: 100%; margin: 0;\"\r\n" //
				+ "! colspan=\"2\" style=\"text-align: center; background-color: #ccf;\"|'''漫画'''\r\n" //
				+ "{{Infobox animanga/Manga\r\n" //
				+ "| タイトル = うみねこのなく頃に\r\n" //
				+ "| 作者 = 竜騎士07（原作・監修）\r\n" //
				+ "| 出版社 = [[スクウェア・エニックス]]\r\n" //
				+ "| 開始日= 2007年12月22日\r\n" //
				+ "| 終了日= 2012年2月2日\r\n" //
				+ "| 巻数= 全20巻\r\n" //
				+ "| その他 = [[うみねこのなく頃に#漫画|詳細は漫画の記事を参照]]\r\n" //
				+ "}}\r\n" //
				+ "{{Infobox animanga/Manga\r\n" //
				+ "| タイトル = うみねこのなく頃に散\r\n" //
				+ "| 作者 = 竜騎士07（原作・監修）\r\n" //
				+ "| 出版社 = スクウェア・エニックス\r\n" //
				+ "| 開始日= 2010年10月22日\r\n" //
				+ "| 終了日= 2015年6月22日\r\n" //
				+ "| 巻数= 全30巻\r\n" //
				+ "| その他 = [[うみねこのなく頃に#漫画|詳細は漫画の記事を参照]]\r\n" //
				+ "}}\r\n" //
				+ "{{Infobox animanga/Manga\r\n" //
				+ "| タイトル = うみねこのなく頃に紫<br />Forgery of the Purple logic\r\n" //
				+ "| 作者 = 竜騎士07（原作出題）\r\n" //
				+ "| 作画 = 珠洲城くるみ\r\n" //
				+ "| 出版社 = [[KADOKAWA]]\r\n" //
				+ "| 掲載誌 = [[月刊コンプエース]]\r\n" //
				+ "| 開始号 = \r\n" //
				+ "| 終了号 = \r\n" //
				+ "| 開始日= \r\n" //
				+ "| 終了日= \r\n" //
				+ "| 巻数 = 全2巻\r\n" //
				+ "| 話数 = 全10話\r\n" //
				+ "| その他 = シナリオ：人比良\r\n" //
				+ "}}\r\n" //
				+ "|}\r\n" //
				+ "|-\r\n" //
				+ "| colspan=\"2\" style=\"padding: 0;\"|\r\n" //
				+ "{| class=\"infobox bordered mw-collapsible innercollapse autocollapse\" style=\"width: 100%; margin: 0;\"\r\n" //
				+ "! colspan=\"2\" style=\"text-align: center; background-color: #ccf;\"|'''小説'''\r\n" //
				+ "{{Infobox animanga/Novel\r\n" //
				+ "| タイトル = うみねこのなく頃に\r\n" //
				+ "| 著者 = 竜騎士07\r\n" //
				+ "| イラスト = [[ともひ]]\r\n" //
				+ "| 出版社 = [[講談社]]\r\n" //
				+ "| レーベル = [[講談社BOX]]\r\n" //
				+ "| 発表期間 = 2009年7月1日 - 2010年8月2日\r\n" //
				+ "| 巻数 = 全8巻\r\n" //
				+ "}}\r\n" //
				+ "{{Infobox animanga/Novel\r\n" //
				+ "| タイトル = うみねこのなく頃に散\r\n" //
				+ "| 著者 = 竜騎士07\r\n" //
				+ "| イラスト = ともひ\r\n" //
				+ "| 出版社 = 講談社\r\n" //
				+ "| レーベル = 講談社BOX\r\n" //
				+ "| 発表期間 = 2012年7月13日 - 2018年9月30日\r\n" //
				+ "| その他 = 考証協力：KEIYA\r\n" //
				+ "| 巻数 = 全7巻\r\n" //
				+ "}}\r\n" //
				+ "{{Infobox animanga/Novel\r\n" //
				+ "| タイトル = うみねこのなく頃に〜最後で最初の贈りもの〜\r\n" //
				+ "| 著者 = 竜騎士07\r\n" //
				+ "| 出版社 = [[双葉社]]\r\n" //
				+ "| 発売日 = 2015年12月18日\r\n" //
				+ "| 巻数 = 単巻\r\n" //
				+ "}}\r\n" //
				+ "|}\r\n" //
				+ "{{Infobox animanga/Footer\r\n" //
				+ "|ウィキプロジェクト= [[プロジェクト:コンピュータゲーム|ゲーム]]・[[プロジェクト:漫画|漫画]]・[[プロジェクト:ライトノベル|ライトノベル]]\r\n" //
				+ "|ウィキポータル= [[Portal:コンピュータゲーム|ゲーム]]・[[Portal:漫画|漫画]]・[[Portal:文学|文学]]\r\n" //
				+ "}}\r\n" //
				+ "『'''うみねこのなく頃に'''』（うみねこのなくころに、英題：Umineko When They Cry）は、[[同人サークル]]『[[07th Expansion]]』による[[日本]]の[[ビジュアルノベル]]作品シリーズである。略称は「'''うみねこ'''」。タイトルは『'''うみねこの{{font color|red|な}}く頃に'''』 のように「な」を赤文字で表記する。\r\n" //
				+ "";
		WikiDocument da = parser.parse(wikiText);

//		System.err.println(da.toString());

		String firstSentence = new WikiLeadExtractor().extractFirstSentence(da);

		System.err.println(firstSentence);

		// "{|" ... "|}" must be recognized as TABLE nodes, and must not leak into the lead.
		assertEquals(3, da.nodes().stream().filter(n -> n.kind() == WikiNode.Kind.TABLE).count());
		assertTrue(firstSentence.startsWith("『うみねこのなく頃に』"));
		assertFalse(firstSentence.contains("{|"));
		assertFalse(firstSentence.contains("|-"));
		assertTrue(firstSentence.endsWith("。"));

	}

	public void testParse_003() throws Exception {
	
			WikiTextParser parser = new WikiTextParser();
			String wikiText = "{{半保護}}\r\n"
					+ "{{otheruseslist|宇宙刑事シリーズおよびメタルヒーローシリーズの第1作|本作品の主題歌|宇宙刑事ギャバン (曲)|映画化作品|宇宙刑事ギャバン THE MOVIE|小説化作品|宇宙刑事ギャバン THE NOVEL}}\r\n"
					+ "{{Pathnav|メタルヒーローシリーズ|宇宙刑事シリーズ|frame=2}}\r\n"
					+ "{|style=\"float: right; text-align:center; border-collapse:collapse; border:2px solid black; white-space:nowrap\"\r\n"
					+ "|-\r\n"
					+ "|colspan=\"3\" style=\"background-color:#99ffff; border:1px solid black; white-space:nowrap\"|'''[[メタルヒーローシリーズ]]'''\r\n"
					+ "|-\r\n"
					+ "!style=\"border:1px solid black; background-color:#99ffff; white-space:nowrap\"|通番\r\n"
					+ "!style=\"border:1px solid black; background-color:#99ffff; white-space:nowrap\"|題名\r\n"
					+ "!style=\"border:1px solid black; background-color:#99ffff; white-space:nowrap\"|放映期間\r\n"
					+ "|-\r\n"
					+ "|style=\"border:1px solid black; background-color:#99ffff; white-space:nowrap\"|'''第1作'''\r\n"
					+ "|style=\"border:1px solid black; white-space:nowrap\"|'''宇宙刑事<br />ギャバン'''\r\n"
					+ "|style=\"border:1px solid black; white-space:nowrap\"|[[1982年]][[3月]]<br />- [[1983年]][[2月]]\r\n"
					+ "|-\r\n"
					+ "|style=\"border:1px solid black; background-color:#99ffff; white-space:nowrap\"|'''第2作'''\r\n"
					+ "|style=\"border:1px solid black; white-space:nowrap\"|[[宇宙刑事シャリバン|宇宙刑事<br />シャリバン]]\r\n"
					+ "|style=\"border:1px solid black; white-space:nowrap\"|1983年[[3月]]<br />- [[1984年]][[2月]]\r\n"
					+ "|}\r\n"
					+ "{{基礎情報 テレビ番組\r\n"
					+ "| 番組名 = 宇宙刑事ギャバン\r\n"
					+ "| ジャンル = [[特撮]][[テレビドラマ]]\r\n"
					+ "| 放送時間 = 金曜 19時30分 - 20時\r\n"
					+ "| 放送分 = 30\r\n"
					+ "| 放送期間 = [[1982年]][[3月5日]]<br />- [[1983年]][[2月25日]]\r\n"
					+ "| 放送枠 = メタルヒーローシリーズ\r\n"
					+ "| 放送回数 = 全44\r\n"
					+ "| 放送国 = {{JPN}}\r\n"
					+ "| 制作局 = [[テレビ朝日]]\r\n"
					+ "| 放送局 = [[オールニッポン・ニュースネットワーク|テレビ朝日系列]]\r\n"
					+ "| 企画 = \r\n"
					+ "| 製作総指揮 = \r\n"
					+ "| 監督 = [[小林義明]] 他\r\n"
					+ "| 原作 = [[八手三郎]]\r\n"
					+ "| 脚本 = [[上原正三]] 他\r\n"
					+ "| プロデューサー = {{Plainlist|\r\n"
					+ "* [[碓氷夕焼]]（テレビ朝日）\r\n"
					+ "* [[吉川進]]\r\n"
					+ "* [[折田至]]（東映）\r\n"
					+ "}}\r\n"
					+ "| 出演者 = {{Plainlist|\r\n"
					+ "* [[大葉健二]]\r\n"
					+ "* [[叶和貴子]]\r\n"
					+ "* [[西沢利明]]\r\n"
					+ "* [[名代杏子]]\r\n"
					+ "* [[鈴木正幸]] 他\r\n"
					+ "}}\r\n"
					+ "| 声の出演 = {{Plainlist|\r\n"
					+ "* [[飯塚昭三]]\r\n"
					+ "* [[渡部猛]]\r\n"
					+ "}}\r\n"
					+ "| ナレーター = [[政宗一成]]\r\n"
					+ "| 音声 = [[モノラル放送]]\r\n"
					+ "| 字幕 = \r\n"
					+ "| データ放送 = \r\n"
					+ "| 音楽 = [[渡辺宙明]]\r\n"
					+ "| OPテーマ = {{Based on|「[[宇宙刑事ギャバン (曲)|宇宙刑事ギャバン]]」|歌：[[串田アキラ]]}}\r\n"
					+ "| EDテーマ = {{Based on|「[[宇宙刑事ギャバン (曲)|星空のメッセージ]]」|歌：串田アキラ}}\r\n"
					+ "| 言語 = [[日本語]]\r\n"
					+ "| 外部リンク = \r\n"
					+ "| 外部リンク名 = \r\n"
					+ "| 特記事項=「[[メタルヒーローシリーズ]]」および「[[宇宙刑事シリーズ]]」 第1作\r\n"
					+ "}}\r\n"
					+ "『'''宇宙刑事ギャバン'''』（うちゅうけいじギャバン）は、[[1982年]]（[[昭和]]57年）[[3月5日]]から[[1983年]]（昭和58年）[[2月25日]]まで、[[テレビ朝日]][[オールニッポン・ニュースネットワーク|系列]]で毎週金曜19時30分 - 20時（[[日本標準時|JST]]）に全44話が放送された、[[東映]]制作の[[特撮テレビ番組一覧|特撮テレビドラマ]]{{R|特撮全史131}}、および作中で主人公が変身するヒーローの名称。\r\n"
					+ "";
			WikiDocument da = parser.parse(wikiText);
	
	//		System.err.println(da.toString());
	
			String firstSentence = new WikiLeadExtractor().extractFirstSentence(da);
	
			System.err.println(firstSentence);
	
			// "{|" ... "|}" must be recognized as TABLE nodes, and must not leak into the lead.
			assertEquals(1, da.nodes().stream().filter(n -> n.kind() == WikiNode.Kind.TABLE).count());
			assertTrue(firstSentence.startsWith("『宇宙刑事ギャバン』"));
			assertFalse(firstSentence.contains("{|"));
			assertFalse(firstSentence.contains("|-"));
			assertTrue(firstSentence.endsWith("。"));
	
		}

	public void testParse_004() throws Exception {
	
			WikiTextParser parser = new WikiTextParser();
			String wikiText = "{{Otheruses}}\r\n"
					+ "{{redirect|ナターレ|その他の用法|ナターレ (曖昧さ回避)}}\r\n"
					+ "{{Infobox Holiday\r\n"
					+ "|holiday_name  = クリスマス\r\n"
					+ "|type          = キリスト教\r\n"
					+ "|longtype      = \r\n"
					+ "|image         = file:Gifts xmas.jpg|サムネイル\r\n"
					+ "|caption       = [[クリスマスツリー]]と[[クリスマスプレゼント]]\r\n"
					+ "|nickname      = 聖誕祭、降誕祭、ノエル\r\n"
					+ "|date          = {{indented plainlist|\r\n"
					+ "* [[12月25日]]（[[西方教会]]および[[東方教会]]の一部）\r\n"
					+ "* [[1月6日]]（[[アルメニア使徒教会]]）\r\n"
					+ "* [[1月7日]]（[[ユリウス暦]]12月25日、[[ギリシャ正教]]）\r\n"
					+ "* [[1月19日]]（ユリウス暦1月6日、[[エルサレム総主教庁#アルメニア使徒教会のエルサレム総主教|アルメニアン・エルサレム総主教庁]]）}}\r\n"
					+ "|significance  = [[キリストの降誕]]を祝う。\r\n"
					+ "|celebrations  = \r\n"
					+ "|relatedto     = [[アドベント|降臨節]]、[[十二夜]]、[[クリスマス・イヴ]]、[[聖ステファノの日]]、[[ボクシング・デー]]、[[神現祭]]、[[聖燭祭]]、[[公現祭]]、[[リトル・クリスマス]]\r\n"
					+ "}}\r\n"
					+ "\r\n"
					+ "クリスマス（{{lang-en|Christmas}}）は、[[イエス・キリスト]]の[[キリストの降誕|降誕]]{{efn2|name=\"koutan\"|多くの伝統的なキリスト教[[キリスト教諸教派の一覧|教派]]で、「[[出産|誕生]]」ではなく「降誕」という語を用いる。また、「降誕」という語は「[[キリストの降誕]]」のみに用いられる。その所以は「[[キリストの降誕#「降誕」という語の意味]]」を参照。}}を記念する[[祭]]で、<ref name=\"日本国語大辞典\">{{Cite Kotobank|word=クリスマス|encyclopedia=小学館「精選版 日本国語大辞典」|accessdate=2022-05-29}}</ref>'''キリスト降誕祭'''（キリストこうたんさい、単に'''降誕祭'''とも）、'''降誕日'''<ref name=\"nskk1990\">{{citation|和書|title=日本聖公会祈祷書|volume-title=1990年版|publisher=日本聖公会管区事務所|year=1991}}</ref>（こうたんび）、'''聖誕祭'''（せいたんさい）、'''ノエル'''（{{lang-fr-short|Noël}}）などとも呼ばれる<ref>{{Citation|和書|year=2019|editor-last=松村|editor-first=明|editor-link=松村明|title=[[大辞林|大辞林 4.0]]|publisher=[[三省堂]]}}</ref>。「クリスマス」という英語は「キリスト（{{lang|en|Christ}}）の[[ミサ]]（{{lang|en|mass}}）」という意味に由来する<ref name=\"日本国語大辞典\" />。\r\n"
					+ "";
			WikiDocument da = parser.parse(wikiText);
	
	//		System.err.println(da.toString());
	
			String firstSentence = new WikiLeadExtractor().extractFirstSentence(da);
	
			System.err.println(firstSentence);

			assertTrue(firstSentence.startsWith("クリスマス（Christmas）は、イエス・キリストの降誕を記念する祭で、"));
			assertTrue(firstSentence.contains("ノエル（Noël）"));
			assertTrue(firstSentence.endsWith("などとも呼ばれる。"));
	
		}

}
