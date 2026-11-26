package com.example.data.repository

import android.util.Log
import com.example.data.model.HadithSection

/**
 * Authoritative classical Arabic book & chapter localization registry for the Seven Books:
 * - الأربعون النووية (ara-nawawi)
 * - صحيح البخاري (ara-bukhari)
 * - صحيح مسلم (ara-muslim)
 * - سنن أبي داود (ara-abudawud)
 * - جامع الترمذي (ara-tirmidhi)
 * - سنن النسائي (ara-nasai)
 * - سنن ابن ماجه (ara-ibnmajah)
 *
 * Keys strictly match `metadata.sections` IDs from fawazahmed0/hadith-api.
 */
object HadithBookCatalog {

    private const val TAG = "HadithBookCatalog"

    data class BookEntry(
        val id: String,
        val arabicTitle: String,
        val englishReference: String,
        val descriptionAr: String = ""
    )

    private val muslimBooks: List<BookEntry> = listOf(
        BookEntry("0", "المقدمة", "Introduction", "مقدمة الإمام مسلم في أصول الرواية وآداب المحدثين"),
        BookEntry("1", "كتاب الإيمان", "The Book of Faith", "أركان الإيمان والإسلام وشعب الإيمان"),
        BookEntry("2", "كتاب الطهارة", "The Book of Purification", "أحكام الوضوء والطهارة والسنن"),
        BookEntry("3", "كتاب الحيض", "The Book of Menstruation", "أحكام الحيض والاستحاضة والغسل"),
        BookEntry("4", "كتاب الصلاة", "The Book of Prayers", "الأذان وصفة الصلاة وأركانها وسننها"),
        BookEntry("5", "كتاب المساجد ومواضع الصلاة", "The Book of Mosques and Places of Prayer", "بناء المساجد وفضل الجماعة ومواقيت الصلاة"),
        BookEntry("6", "كتاب صلاة المسافرين وقصرها", "The Book of Prayer - Travellers", "صلاة القصر وقيام الليل وتلاوة القرآن"),
        BookEntry("7", "كتاب الجمعة", "The Book of Prayer - Friday", "آداب يوم الجمعة وخطبتها وصلاتها"),
        BookEntry("8", "كتاب صلاة العيدين", "The Book of Prayer - Two Eids", "أحكام صلاة عيد الفطر وعيد الأضحى"),
        BookEntry("9", "كتاب صلاة الاستسقاء", "The Book of Prayer - Rain", "سنة صلاة الاستسقاء والدعاء بالغيث"),
        BookEntry("10", "كتاب الكسوف", "The Book of Prayer - Eclipses", "صلاة الكسوف والخسوف وعظتها"),
        BookEntry("11", "كتاب الجنائز", "The Book of Prayer - Funerals", "تجهيز الميت والصلاة عليه واتباع الجنائز"),
        BookEntry("12", "كتاب الزكاة", "The Book of Zakat", "فريضة الزكاة ومصارفها والصدقات"),
        BookEntry("13", "كتاب الصيام", "The Book of Fasting", "أحكام صوم رمضان وليلة القدر وصيام التطوع"),
        BookEntry("14", "كتاب الاعتكاف", "The Book of I'tikaf", "سنة الاعتكاف في العشر الأواخر"),
        BookEntry("15", "كتاب الحج", "The Book of Pilgrimage", "مناسك الحج والعمرة وزيارة المسجد النبوي"),
        BookEntry("16", "كتاب النكاح", "The Book of Marriage", "أحكام الزواج والخطبة والولي والمهر"),
        BookEntry("17", "كتاب الرضاع", "The Book of Suckling", "أحكام الرضاعة المحرِّمة وحقوق الزوجين"),
        BookEntry("18", "كتاب الطلاق", "The Book of Divorce", "أحكام الطلاق والعدة والنفقة"),
        BookEntry("19", "كتاب اللعان", "The Book of Invoking Curses", "أحكام اللعان وما يترتب عليه"),
        BookEntry("20", "كتاب العتق", "The Book of Emancipating Slaves", "فضل العتق وأحكام الولاء والمكاتبة"),
        BookEntry("21", "كتاب البيوع", "The Book of Transactions", "البيوع المشروعة والبيوع المنهي عنها"),
        BookEntry("22", "كتاب المساقاة", "The Book of Musaqah", "المساقاة والمزارعة والربا والقرض"),
        BookEntry("23", "كتاب الفرائض", "The Book of the Rules of Inheritance", "قسمة المواريث والفروض الشرعية"),
        BookEntry("24", "كتاب الهبات", "The Book of Gifts", "أحكام الهبة والعطية والعمري"),
        BookEntry("25", "كتاب الوصية", "The Book of Wills", "أحكام الوصية والوقف والثلث"),
        BookEntry("26", "كتاب النذر", "The Book of Vows", "أحكام النذر والوفاء به"),
        BookEntry("27", "كتاب الأيمان", "The Book of Oaths", "الحلف بالله وكفارة اليمين"),
        BookEntry("28", "كتاب القسامة والمحاربين والقصاص والديات", "The Book of Oaths, Muharibin, Qasas (Retaliation), and Diyat (Blood Money)", "القسامة وأحكام الدماء والقصاص والديات"),
        BookEntry("29", "كتاب الحدود", "The Book of Legal Punishments", "الحدود الشرعية والتثبت فيها"),
        BookEntry("30", "كتاب الأقضية", "The Book of Judicial Decisions", "آداب القضاء والبينات والحكم بالعدل"),
        BookEntry("31", "كتاب اللقطة", "The Book of Lost Property", "أحكام اللقطة والضيافة"),
        BookEntry("32", "كتاب الجهاد والسير", "The Book of Jihad and Expeditions", "غزوات النبي ﷺ وآداب الجهاد والمعاهدات"),
        BookEntry("33", "كتاب الإمارة", "The Book on Government", "الولاية والسمع والطاعة والشورى"),
        BookEntry("34", "كتاب الصيد والذبائح وما يؤكل من الحيوان", "The Book of Hunting, Slaughter, and what may be Eaten", "أحكام الصيد والتذكية والمباح من الأطعمة"),
        BookEntry("35", "كتاب الأضاحي", "The Book of Sacrifices", "سنة الأضحية والعقيقة ووقتها"),
        BookEntry("36", "كتاب الأشربة", "The Book of Drinks", "الأشربة المباحة وتحريم المسكرات وآداب الشرب"),
        BookEntry("37", "كتاب اللباس والزينة", "The Book of Clothes and Adornment", "آداب اللباس والتجمل والتواضع"),
        BookEntry("38", "كتاب الآداب", "The Book of Manners and Etiquette", "الاستئذان وتسمية المولود وآداب المجالس"),
        BookEntry("39", "كتاب السلام", "The Book of Greetings", "إفشاء السلام والتداوي والرقية والطب"),
        BookEntry("40", "كتاب الألفاظ من الأدب وغيرها", "The Book Concerning the Use of Correct Words", "تهذيب الألفاظ واجتناب ما ينهى عنه"),
        BookEntry("41", "كتاب الشعر", "The Book of Poetry", "ضوابط الشعر والحكمة والبيان"),
        BookEntry("42", "كتاب الرؤيا", "The Book of Dreams", "أحكام الرؤيا الصالحة وآدابها"),
        BookEntry("43", "كتاب الفضائل", "The Book of Virtues", "شمائل النبي ﷺ ومعجزاته وفضائله"),
        BookEntry("44", "كتاب فضائل الصحابة رضي الله عنهم", "The Book of the Merits of the Companions", "مناقب الصحابة وأمهات المؤمنين والأنصار"),
        BookEntry("45", "كتاب البر والصلة والآداب", "The Book of Virtue, Enjoining Good Manners, and Joining of the Ties of Kinship", "بر الوالدين وصلة الرحم وحسن الخلق"),
        BookEntry("46", "كتاب القدر", "The Book of Destiny", "الإيمان بالقدر خيره وشره"),
        BookEntry("47", "كتاب العلم", "The Book of Knowledge", "فضل العلم والتمسك بالكتاب والسنة"),
        BookEntry("48", "كتاب الذكر والدعاء والتوبة والاستغفار", "The Book Pertaining to the Remembrance of Allah, Supplication, Repentance and Seeking Forgiveness", "فضائل الذكر والأدعية المأثورة والاستغفار"),
        BookEntry("49", "كتاب الرقاق", "The Book of Heart-Melting Traditions", "مواعظ ترقيق القلوب والزهد"),
        BookEntry("50", "كتاب التوبة", "The Book of Repentance", "سعة رحمة الله وقبول التوبة"),
        BookEntry("51", "كتاب صفات المنافقين وأحكامهم", "Characteristics of The Hypocrites And Rulings Concerning Them", "علامات النفاق والتحذير منه"),
        BookEntry("52", "كتاب صفة القيامة والجنة والنار", "Characteristics of the Day of Judgment, Paradise, and Hell", "أهوال القيامة والحساب والشفاعة"),
        BookEntry("53", "كتاب الجنة وصفة نعيمها وأهلها", "The Book of Paradise, its Description, its Bounties and its Inhabitants", "نعيم الجنة ودرجات أهلها"),
        BookEntry("54", "كتاب الفتن وأشراط الساعة", "The Book of Tribulations and Portents of the Last Hour", "أمارات الساعة والاعتصام زمن الفتن"),
        BookEntry("55", "كتاب الزهد والرقائق", "The Book of Zuhd and Softening of Hearts", "الزهد في الدنيا والعمل للآخرة"),
        BookEntry("56", "كتاب التفسير", "The Book of Commentary on the Qur'an", "أسباب النزول وتفسير الآيات عن الصحابة")
    )

    private val bukhariBooks: List<BookEntry> = listOf(
        BookEntry("1", "كتاب بدء الوحي", "Revelation"),
        BookEntry("2", "كتاب الإيمان", "Belief"),
        BookEntry("3", "كتاب العلم", "Knowledge"),
        BookEntry("4", "كتاب الوضوء", "Ablutions (Wudu')"),
        BookEntry("5", "كتاب الغسل", "Bathing (Ghusl)"),
        BookEntry("6", "كتاب الحيض", "Menstrual Periods"),
        BookEntry("7", "كتاب التيمم", "Rubbing hands and feet with dust (Tayammum)"),
        BookEntry("8", "كتاب الصلاة", "Prayers (Salat)"),
        BookEntry("9", "كتاب مواقيت الصلاة", "Times of the Prayers"),
        BookEntry("10", "كتاب الأذان", "Call to Prayers (Adhaan)"),
        BookEntry("11", "كتاب الجمعة", "Friday Prayer"),
        BookEntry("12", "كتاب صلاة الخوف", "Fear Prayer"),
        BookEntry("13", "كتاب العيدين", "The Two Festivals (Eids)"),
        BookEntry("14", "كتاب الوتر", "Witr Prayer"),
        BookEntry("15", "كتاب الاستسقاء", "Invoking Allah for Rain (Istisqaa)"),
        BookEntry("16", "كتاب الكسوف", "Eclipses"),
        BookEntry("17", "كتاب سجود القرآن", "Prostration During Recital of Qur'an"),
        BookEntry("18", "كتاب التقصير", "Shortening the Prayers (At-Taqseer)"),
        BookEntry("19", "كتاب التهجد", "Prayer at Night (Tahajjud)"),
        BookEntry("20", "كتاب فضل الصلاة في مسجد مكة والمدينة", "Virtues of Prayer at Masjid Makkah and Madinah"),
        BookEntry("21", "كتاب العمل في الصلاة", "Actions while Praying"),
        BookEntry("22", "كتاب السهو", "Forgetfulness in Prayer"),
        BookEntry("23", "كتاب الجنائز", "Funerals (Al-Janaa'iz)"),
        BookEntry("24", "كتاب الزكاة", "Obligatory Charity Tax (Zakat)"),
        BookEntry("25", "كتاب الحج", "Hajj (Pilgrimage)"),
        BookEntry("26", "كتاب العمرة", "`Umrah (Minor pilgrimage)"),
        BookEntry("27", "كتاب المحصر", "Pilgrims Prevented from Completing the Pilgrimage"),
        BookEntry("28", "كتاب جزاء الصيد", "Penalty of Hunting while on Pilgrimage"),
        BookEntry("29", "كتاب فضائل المدينة", "Virtues of Madinah"),
        BookEntry("30", "كتاب الصوم", "Fasting"),
        BookEntry("31", "كتاب صلاة التراويح", "Praying at Night in Ramadaan (Taraweeh)"),
        BookEntry("32", "كتاب فضل ليلة القدر", "Virtues of the Night of Qadr"),
        BookEntry("33", "كتاب الاعتكاف", "Retiring to a Mosque for Remembrance of Allah (I'tikaf)"),
        BookEntry("34", "كتاب البيوع", "Sales and Trade"),
        BookEntry("35", "كتاب السلم", "Sales in which a Price is paid for Goods to be Delivered Later (As-Salam)"),
        BookEntry("36", "كتاب الشفعة", "Shuf'a"),
        BookEntry("37", "كتاب الإجارة", "Hiring"),
        BookEntry("38", "كتاب الحوالات", "Transferance of a Debt from One Person to Another (Al-Hawaala)"),
        BookEntry("39", "كتاب الكفالة", "Kafalah"),
        BookEntry("40", "كتاب الوكالة", "Representation, Authorization, Business by Proxy"),
        BookEntry("41", "كتاب المزارعة", "Agriculture"),
        BookEntry("42", "كتاب المساقاة", "Distribution of Water"),
        BookEntry("43", "كتاب في الاستقراض وأداء الديون والحجر والتفليس", "Loans, Payment of Loans, Freezing of Property, Bankruptcy"),
        BookEntry("44", "كتاب الخصومات", "Khusoomaat"),
        BookEntry("45", "كتاب في اللقطة", "Lost Things Picked up by Someone (Luqatah)"),
        BookEntry("46", "كتاب المظالم والغصب", "Oppressions"),
        BookEntry("47", "كتاب الشركة", "Partnership"),
        BookEntry("48", "كتاب الرهن", "Mortgaging"),
        BookEntry("49", "كتاب العتق", "Manumission of Slaves"),
        BookEntry("50", "كتاب المكاتب", "Makaatib"),
        BookEntry("51", "كتاب الهبة وفضلها والتحريض عليها", "Gifts"),
        BookEntry("52", "كتاب الشهادات", "Witnesses"),
        BookEntry("53", "كتاب الصلح", "Peacemaking"),
        BookEntry("54", "كتاب الشروط", "Conditions"),
        BookEntry("55", "كتاب الوصايا", "Wills and Testaments (Wasaayaa)"),
        BookEntry("56", "كتاب الجهاد والسير", "Fighting for the Cause of Allah (Jihaad)"),
        BookEntry("57", "كتاب فرض الخمس", "One-fifth of Booty to the Cause of Allah (Khumus)"),
        BookEntry("58", "كتاب الجزية والموادعة", "Jizyah and Mawaada'ah"),
        BookEntry("59", "كتاب بدء الخلق", "Beginning of Creation"),
        BookEntry("60", "كتاب أحاديث الأنبياء", "Prophets"),
        BookEntry("61", "كتاب المناقب", "Virtues and Merits of the Prophet (pbuh) and his Companions"),
        BookEntry("62", "كتاب فضائل أصحاب النبي ﷺ", "Companions of the Prophet"),
        BookEntry("63", "كتاب مناقب الأنصار", "Merits of the Helpers in Madinah (Ansaar)"),
        BookEntry("64", "كتاب المغازي", "Military Expeditions led by the Prophet (pbuh) (Al-Maghaazi)"),
        BookEntry("65", "كتاب التفسير", "Prophetic Commentary on the Qur'an (Tafseer of the Prophet (pbuh))"),
        BookEntry("66", "كتاب فضائل القرآن", "Virtues of the Qur'an"),
        BookEntry("67", "كتاب النكاح", "Wedlock, Marriage (Nikaah)"),
        BookEntry("68", "كتاب الطلاق", "Divorce"),
        BookEntry("69", "كتاب النفقات", "Supporting the Family"),
        BookEntry("70", "كتاب الأطعمة", "Food, Meals"),
        BookEntry("71", "كتاب العقيقة", "Sacrifice on Occasion of Birth (`Aqiqa)"),
        BookEntry("72", "كتاب الذبائح والصيد", "Hunting, Slaughtering"),
        BookEntry("73", "كتاب الأضاحي", "Al-Adha Festival Sacrifice (Adaahi)"),
        BookEntry("74", "كتاب الأشربة", "Drinks"),
        BookEntry("75", "كتاب المرضى", "Patients"),
        BookEntry("76", "كتاب الطب", "Medicine"),
        BookEntry("77", "كتاب اللباس", "Dress"),
        BookEntry("78", "كتاب الأدب", "Good Manners and Form (Al-Adab)"),
        BookEntry("79", "كتاب الاستئذان", "Asking Permission"),
        BookEntry("80", "كتاب الدعوات", "Invocations"),
        BookEntry("81", "كتاب الرقاق", "To make the Heart Tender (Ar-Riqaq)"),
        BookEntry("82", "كتاب القدر", "Divine Will (Al-Qadar)"),
        BookEntry("83", "كتاب الأيمان والنذور", "Oaths and Vows"),
        BookEntry("84", "كتاب كفارات الأيمان", "Expiation for Unfulfilled Oaths"),
        BookEntry("85", "كتاب الفرائض", "Laws of Inheritance (Al-Faraa'id)"),
        BookEntry("86", "كتاب الحدود", "Limits and Punishments set by Allah (Hudood)"),
        BookEntry("87", "كتاب الديات", "Blood Money (Ad-Diyat)"),
        BookEntry("88", "كتاب استتابة المرتدين والمعاندين وقتالهم", "Apostates"),
        BookEntry("89", "كتاب الإكراه", "(Statements made under) Coercion"),
        BookEntry("90", "كتاب الحيل", "Tricks"),
        BookEntry("91", "كتاب التعبير", "Interpretation of Dreams"),
        BookEntry("92", "كتاب الفتن", "Afflictions and the End of the World"),
        BookEntry("93", "كتاب الأحكام", "Judgments (Ahkaam)"),
        BookEntry("94", "كتاب التمني", "Wishes"),
        BookEntry("95", "كتاب أخبار الآحاد", "Accepting Information Given by a Truthful Person"),
        BookEntry("96", "كتاب الاعتصام بالكتاب والسنة", "Holding Fast to the Qur'an and Sunnah"),
        BookEntry("97", "كتاب التوحيد", "Oneness, Uniqueness of Allah (Tawheed)")
    )

    private val abuDawudBooks: List<BookEntry> = listOf(
        BookEntry("1", "كتاب الطهارة", "Purification (Kitab Al-Taharah)"),
        BookEntry("2", "كتاب الصلاة", "Prayer (Kitab Al-Salat)"),
        BookEntry("3", "كتاب صلاة الاستسقاء", "The Book Of The Prayer For Rain (Kitab al-Istisqa')"),
        BookEntry("4", "كتاب صلاة السفر", "Prayer (Kitab Al-Salat): Detailed Rules of Law about the Prayer during Journey"),
        BookEntry("5", "كتاب التطوع", "Prayer (Kitab Al-Salat): Voluntary Prayers"),
        BookEntry("6", "كتاب شهر رمضان", "Prayer (Kitab Al-Salat): Detailed Injunctions about Ramadan"),
        BookEntry("7", "كتاب سجود القرآن", "Prayer (Kitab Al-Salat): Prostration while reciting the Qur'an"),
        BookEntry("8", "كتاب الوتر", "Prayer (Kitab Al-Salat): Detailed Injunctions about Witr"),
        BookEntry("9", "كتاب الزكاة", "Zakat (Kitab Al-Zakat)"),
        BookEntry("10", "كتاب اللقطة", "The Book of Lost and Found Items"),
        BookEntry("11", "كتاب المناسك والحج", "The Rites of Hajj (Kitab Al-Manasik Wa'l-Hajj)"),
        BookEntry("12", "كتاب النكاح", "Marriage (Kitab Al-Nikah)"),
        BookEntry("13", "كتاب الطلاق", "Divorce (Kitab Al-Talaq)"),
        BookEntry("14", "كتاب الصيام", "Fasting (Kitab Al-Siyam)"),
        BookEntry("15", "كتاب الجهاد", "Jihad (Kitab Al-Jihad)"),
        BookEntry("16", "كتاب الضحايا", "Sacrifice (Kitab Al-Dahaya)"),
        BookEntry("17", "كتاب الصيد", "Game (Kitab Al-Said)"),
        BookEntry("18", "كتاب الوصايا", "Wills (Kitab Al-Wasaya)"),
        BookEntry("19", "كتاب الفرائض", "Shares of Inheritance (Kitab Al-Fara'id)"),
        BookEntry("20", "كتاب الخراج والإمارة والفيء", "Tribute, Spoils, and Rulership (Kitab Al-Kharaj, Wal-Fai' Wal-Imarah)"),
        BookEntry("21", "كتاب الجنائز", "Funerals (Kitab Al-Jana'iz)"),
        BookEntry("22", "كتاب الأيمان والنذور", "Oaths and Vows (Kitab Al-Aiman Wa Al-Nudhur)"),
        BookEntry("23", "كتاب البيوع", "Commercial Transactions (Kitab Al-Buyu)"),
        BookEntry("24", "كتاب الإجارة", "Wages (Kitab Al-Ijarah)"),
        BookEntry("25", "كتاب الأقضية", "The Office of the Judge (Kitab Al-Aqdiyah)"),
        BookEntry("26", "كتاب العلم", "Knowledge (Kitab Al-Ilm)"),
        BookEntry("27", "كتاب الأشربة", "Drinks (Kitab Al-Ashribah)"),
        BookEntry("28", "كتاب الأطعمة", "Foods (Kitab Al-At'imah)"),
        BookEntry("29", "كتاب الطب", "Medicine (Kitab Al-Tibb)"),
        BookEntry("30", "كتاب الكهانة والتطير", "Divination and Omens (Kitab Al-Kahanah Wa Al-Tatayyur)"),
        BookEntry("31", "كتاب العتق", "The Book of Manumission of Slaves"),
        BookEntry("32", "كتاب الحروف والقراءات", "Dialects and Readings of the Qur'an (Kitab Al-Huruf Wa Al-Qira'at)"),
        BookEntry("33", "كتاب الحمام", "Hot Baths (Kitab Al-Hammam)"),
        BookEntry("34", "كتاب اللباس", "Clothing (Kitab Al-Libas)"),
        BookEntry("35", "كتاب الترجل", "Combing the Hair (Kitab Al-Tarajjul)"),
        BookEntry("36", "كتاب الخاتم", "Signet-Rings (Kitab Al-Khatam)"),
        BookEntry("37", "كتاب الفتن والملاحم", "Trials and Fierce Battles (Kitab Al-Fitan Wa Al-Malahim)"),
        BookEntry("38", "كتاب المهدي", "The Promised Deliverer (Kitab Al-Mahdi)"),
        BookEntry("39", "كتاب الملاحم", "Battles (Kitab Al-Malahim)"),
        BookEntry("40", "كتاب الحدود", "Prescribed Punishments (Kitab Al-Hudud)"),
        BookEntry("41", "كتاب الديات", "Types of Blood-Wit (Kitab Al-Diyat)"),
        BookEntry("42", "كتاب السنة", "Model Behavior of the Prophet (Kitab Al-Sunnah)"),
        BookEntry("43", "كتاب الأدب", "General Behavior (Kitab Al-Adab)")
    )

    private val tirmidhiBooks: List<BookEntry> = listOf(
        BookEntry("1", "أبواب الطهارة", "The Book on Purification"),
        BookEntry("2", "أبواب الصلاة", "The Book on Salat (Prayer)"),
        BookEntry("3", "أبواب الوتر", "The Book on Al-Witr"),
        BookEntry("4", "أبواب الجمعة", "The Book on the Day of Friday"),
        BookEntry("5", "أبواب العيدين", "The Book on the Two Eids"),
        BookEntry("6", "أبواب السفر", "The Book on Traveling"),
        BookEntry("7", "أبواب الزكاة", "The Book on Zakat"),
        BookEntry("8", "أبواب الصوم", "The Book on Fasting"),
        BookEntry("9", "أبواب الحج", "The Book on Hajj"),
        BookEntry("10", "أبواب الجنائز", "The Book on Jana''iz (Funerals)"),
        BookEntry("11", "أبواب النكاح", "The Book on Marriage"),
        BookEntry("12", "أبواب الرضاع", "The Book on Suckling"),
        BookEntry("13", "أبواب الطلاق واللعان", "The Book on Divorce and Li'an"),
        BookEntry("14", "أبواب البيوع", "The Book on Business"),
        BookEntry("15", "أبواب الأحكام عن رسول الله ﷺ", "The Chapters On Judgements From The Messenger of Allah"),
        BookEntry("16", "أبواب الديات", "The Book on Blood Money"),
        BookEntry("17", "أبواب الحدود", "The Book on Legal Punishments (Al-Hudud)"),
        BookEntry("18", "أبواب الصيد", "The Book on Hunting"),
        BookEntry("19", "أبواب الأضاحي", "The Book on Sacrifices"),
        BookEntry("20", "أبواب النذور والأيمان", "The Book on Vows and Oaths"),
        BookEntry("21", "أبواب السير", "The Book on Military Expeditions"),
        BookEntry("22", "أبواب فضائل الجهاد", "The Book on Virtues of Jihad"),
        BookEntry("23", "أبواب الجهاد", "The Book on Jihad"),
        BookEntry("24", "أبواب اللباس", "The Book on Clothing"),
        BookEntry("25", "أبواب الأطعمة", "The Book on Food"),
        BookEntry("26", "أبواب الأشربة", "The Book on Drinks"),
        BookEntry("27", "أبواب البر والصلة", "Chapters on Righteousness And Maintaining Good Relations With Relatives"),
        BookEntry("28", "أبواب الطب", "Chapters on Medicine"),
        BookEntry("29", "أبواب الفرائض", "Chapters On Inheritance"),
        BookEntry("30", "أبواب الوصايا", "Chapters On Wasaya (Wills and Testament)"),
        BookEntry("31", "أبواب الولاء والهبة", "Chapters On Wala' And Gifts"),
        BookEntry("32", "أبواب القدر", "Chapters On Al-Qadar"),
        BookEntry("33", "أبواب الفتن", "Chapters On Al-Fitan"),
        BookEntry("34", "أبواب الرؤيا", "Chapters On Dreams"),
        BookEntry("35", "أبواب الشهادات", "Chapters On Witnesses"),
        BookEntry("36", "أبواب الزهد", "Chapters On Zuhd"),
        BookEntry("37", "أبواب صفة القيامة والرقائق والورع", "Chapters on the description of the Day of Judgement, Ar-Riqaq, and Al-Wara'"),
        BookEntry("38", "أبواب صفة الجنة", "Chapters on the description of Paradise"),
        BookEntry("39", "أبواب صفة جهنم", "The Book on the Description of Hellfire"),
        BookEntry("40", "أبواب الإيمان", "The Book on Faith"),
        BookEntry("41", "أبواب العلم", "Chapters on Knowledge"),
        BookEntry("42", "أبواب الاستئذان والآداب", "Chapters on Seeking Permission"),
        BookEntry("43", "أبواب الأدب", "Chapters on Manners"),
        BookEntry("44", "أبواب الأمثال", "Chapters on Parables"),
        BookEntry("45", "أبواب فضائل القرآن", "Chapters on The Virtues of the Qur'an"),
        BookEntry("46", "أبواب القراءات", "Chapters on Recitation"),
        BookEntry("47", "أبواب تفسير القرآن", "Chapters on Tafsir"),
        BookEntry("48", "أبواب الدعوات", "Chapters on Supplication"),
        BookEntry("49", "أبواب المناقب", "Chapters on Virtues")
    )

    private val nasaiBooks: List<BookEntry> = listOf(
        BookEntry("1", "كتاب الطهارة", "The Book of Purification"),
        BookEntry("2", "كتاب المياه", "The Book of Water"),
        BookEntry("3", "كتاب الحيض والاستحاضة", "The Book of Menstruation and Istihadah"),
        BookEntry("4", "كتاب الغسل والتيمم", "The Book of Ghusl and Tayammum"),
        BookEntry("5", "كتاب الصلاة", "The Book of Salah"),
        BookEntry("6", "كتاب المواقيت", "The Book of the Times (of Prayer)"),
        BookEntry("7", "كتاب الأذان", "The Book of the Adhan (The Call to Prayer)"),
        BookEntry("8", "كتاب المساجد", "The Book of the Masjids"),
        BookEntry("9", "كتاب القبلة", "The Book of the Qiblah"),
        BookEntry("10", "كتاب الإمامة", "The Book of Leading the Prayer (Al-Imamah)"),
        BookEntry("11", "كتاب الافتتاح", "The Book of the Commencement of the Prayer"),
        BookEntry("12", "كتاب التطبيق", "The Book of The At-Tatbiq (Clasping One's Hands Together)"),
        BookEntry("13", "كتاب السهو", "The Book of Forgetfulness (In Prayer)"),
        BookEntry("14", "كتاب الجمعة", "The Book of Jumu'ah (Friday Prayer)"),
        BookEntry("15", "كتاب تقصير الصلاة في السفر", "The Book of Shortening the Prayer When Traveling"),
        BookEntry("16", "كتاب الكسوف", "The Book of Eclipses"),
        BookEntry("17", "كتاب الاستسقاء", "The Book of Praying for Rain (Al-Istisqa')"),
        BookEntry("18", "كتاب صلاة الخوف", "The Book of the Fear Prayer"),
        BookEntry("19", "كتاب صلاة العيدين", "The Book of the Prayer for the Two 'Eids"),
        BookEntry("20", "كتاب قيام الليل وتطوع النهار", "The Book of Qiyam Al-Lail (The Night Prayer) and Voluntary Prayers During the Day"),
        BookEntry("21", "كتاب الجنائز", "The Book of Funerals"),
        BookEntry("22", "كتاب الصيام", "The Book of Fasting"),
        BookEntry("23", "كتاب الزكاة", "The Book of Zakah"),
        BookEntry("24", "كتاب مناسك الحج", "The Book of Hajj"),
        BookEntry("25", "كتاب الجهاد", "The Book of Jihad"),
        BookEntry("26", "كتاب النكاح", "The Book of Marriage"),
        BookEntry("27", "كتاب الطلاق", "The Book of Divorce"),
        BookEntry("28", "كتاب الخيل", "The Book of Horses, Races and Shooting"),
        BookEntry("29", "كتاب الإحباس (الوقف)", "The Book of Endowments"),
        BookEntry("30", "كتاب الوصايا", "The Book of Wills"),
        BookEntry("31", "كتاب النُّحْل", "The Book of Presents"),
        BookEntry("32", "كتاب الهبة", "The Book of Gifts"),
        BookEntry("33", "كتاب الرقبى", "The Book of ar-Ruqba"),
        BookEntry("34", "كتاب العمرى", "The Book of 'Umra"),
        BookEntry("35", "كتاب الأيمان والنذور والمزارعة", "The Book of Agriculture"),
        BookEntry("36", "كتاب عشرة النساء", "The Book of the Kind Treatment of Women"),
        BookEntry("37", "كتاب تحريم الدم", "The Book of Fighting [The Prohibition of Bloodshed]"),
        BookEntry("38", "كتاب قسم الفيء", "The Book of Distribution of Al-Fay'"),
        BookEntry("39", "كتاب البيعة", "The Book of al-Bay'ah"),
        BookEntry("40", "كتاب العقيقة", "The Book of al-'Aqiqah"),
        BookEntry("41", "كتاب الفرع والعتيرة", "The Book of al-Fara' and al-'Atirah"),
        BookEntry("42", "كتاب الصيد والذبائح", "The Book of Hunting and Slaughtering"),
        BookEntry("43", "كتاب الضحايا", "The Book of ad-Dahaya (Sacrifices)"),
        BookEntry("44", "كتاب البيوع", "The Book of Financial Transactions"),
        BookEntry("45", "كتاب القسامة", "The Book of Oaths (qasamah), Retaliation and Blood Money"),
        BookEntry("46", "كتاب قطع السارق", "The Book of Cutting off the Hand of the Thief"),
        BookEntry("47", "كتاب الإيمان وشرائعه", "The Book Of Faith and its Signs"),
        BookEntry("48", "كتاب الزينة من السنن", "The Book of Adornment"),
        BookEntry("49", "كتاب آداب القضاة", "The Book of the Etiquette of Judges"),
        BookEntry("50", "كتاب الاستعاذة", "The Book of Seeking Refuge with Allah"),
        BookEntry("51", "كتاب الأشربة", "The Book of Drinks")
    )

    private val ibnMajahBooks: List<BookEntry> = listOf(
        BookEntry("0", "مقدمة السنن (كتاب السنة)", "The Book of the Sunnah"),
        BookEntry("1", "كتاب الطهارة وسننها", "The Book of Purification and its Sunnah"),
        BookEntry("2", "كتاب الصلاة", "The Book of the Prayer"),
        BookEntry("3", "كتاب الأذان والسنة فيها", "The Book of the Adhan and the Sunnah Regarding It"),
        BookEntry("4", "كتاب المساجد والجماعات", "The Book On The Mosques And The Congregations"),
        BookEntry("5", "كتاب إقامة الصلاة والسنة فيها", "Establishing the Prayer and the Sunnah Regarding Them"),
        BookEntry("6", "كتاب الجنائز", "Chapters Regarding Funerals"),
        BookEntry("7", "كتاب الصيام", "Fasting"),
        BookEntry("8", "كتاب الزكاة", "The Chapters Regarding Zakat"),
        BookEntry("9", "كتاب النكاح", "The Chapters on Marriage"),
        BookEntry("10", "كتاب الطلاق", "The Chapters on Divorce"),
        BookEntry("11", "كتاب الكفارات", "The Chapters on Expiation"),
        BookEntry("12", "كتاب التجارات", "The Chapters on Business Transactions"),
        BookEntry("13", "كتاب الأحكام", "The Chapters on Rulings"),
        BookEntry("14", "كتاب الهبات", "The Chapters on Gifts"),
        BookEntry("15", "كتاب الصدقات", "The Chapters on Charity"),
        BookEntry("16", "كتاب الرهون", "The Chapters on Pawning"),
        BookEntry("17", "كتاب الشفعة", "The Chapters on Pre-emption"),
        BookEntry("18", "كتاب اللقطة", "The Chapters on Lost Property"),
        BookEntry("19", "كتاب العتق", "The Chapters on Manumission (of Slaves)"),
        BookEntry("20", "كتاب الحدود", "The Chapters on Legal Punishments"),
        BookEntry("21", "كتاب الديات", "The Chapters on Blood Money"),
        BookEntry("22", "كتاب الوصايا", "The Chapters on Wills"),
        BookEntry("23", "كتاب الفرائض", "Chapters on Shares of Inheritance"),
        BookEntry("24", "كتاب الجهاد", "The Chapters on Jihad"),
        BookEntry("25", "كتاب المناسك", "Chapters on Hajj Rituals"),
        BookEntry("26", "كتاب الأضاحي", "Chapters on Sacrifices"),
        BookEntry("27", "كتاب الذبائح", "Chapters on Slaughtering"),
        BookEntry("28", "كتاب الصيد", "Chapters on Hunting"),
        BookEntry("29", "كتاب الأطعمة", "Chapters on Food"),
        BookEntry("30", "كتاب الأشربة", "Chapters on Drinks"),
        BookEntry("31", "كتاب الطب", "Chapters on Medicine"),
        BookEntry("32", "كتاب اللباس", "Chapters on Dress"),
        BookEntry("33", "كتاب الأدب", "Etiquette"),
        BookEntry("34", "كتاب الدعاء", "Supplication"),
        BookEntry("35", "كتاب تعبير الرؤيا", "Interpretation of Dreams"),
        BookEntry("36", "كتاب الفتن", "Tribulations"),
        BookEntry("37", "كتاب الزهد", "Zuhd")
    )

    private val booksByCollection: Map<String, List<BookEntry>> = mapOf(
        "ara-muslim" to muslimBooks,
        "ara-bukhari" to bukhariBooks,
        "ara-abudawud" to abuDawudBooks,
        "ara-tirmidhi" to tirmidhiBooks,
        "ara-nasai" to nasaiBooks,
        "ara-ibnmajah" to ibnMajahBooks
    )

    private val indexedByCollectionAndId: Map<String, Map<String, BookEntry>> =
        booksByCollection.mapValues { (_, entries) -> entries.associateBy { it.id } }

    private val indexedByNormalizedEn: Map<String, BookEntry> = buildMap {
        booksByCollection.values.flatten().forEach { entry ->
            putIfAbsent(normalizeEnglishKey(entry.englishReference), entry)
        }
    }

    private fun normalizeEnglishKey(raw: String): String {
        return raw.trim().lowercase().replace(Regex("\\s+"), " ")
    }

    fun getSectionsForCollection(collectionId: String): List<HadithSection> {
        if (collectionId == "ara-nawawi") {
            return listOf(
                HadithSection(
                    id = "all",
                    nameAr = "جميع الأحاديث الأربعين",
                    nameEn = "Complete 40 Hadiths",
                    hadithCount = 42,
                    descriptionAr = "متن الأربعين النووية كاملاً مع التلاوة الصوتية للشيخ أحمد النفيس"
                )
            )
        }

        val entries = booksByCollection[collectionId] ?: return emptyList()
        return entries.map { entry ->
            HadithSection(
                id = entry.id,
                nameAr = entry.arabicTitle,
                nameEn = entry.englishReference,
                descriptionAr = entry.descriptionAr
            )
        }
    }

    fun localizeSection(
        collectionId: String,
        sectionId: String,
        rawNameEn: String,
        hadithCount: Int? = null
    ): HadithSection {
        val byId = indexedByCollectionAndId[collectionId]?.get(sectionId)
        val byEn = if (byId == null && rawNameEn.isNotBlank()) {
            indexedByNormalizedEn[normalizeEnglishKey(rawNameEn)]
        } else null

        val match = byId ?: byEn
        if (match != null) {
            return HadithSection(
                id = sectionId,
                nameAr = match.arabicTitle,
                nameEn = rawNameEn.ifBlank { match.englishReference },
                hadithCount = hadithCount,
                descriptionAr = match.descriptionAr
            )
        }

        Log.w(TAG, "Unmapped Hadith section encountered: collectionId=$collectionId, sectionId=$sectionId, rawNameEn=$rawNameEn")
        val fallbackAr = "الباب رقم $sectionId"
        return HadithSection(
            id = sectionId,
            nameAr = fallbackAr,
            nameEn = rawNameEn,
            hadithCount = hadithCount,
            descriptionAr = ""
        )
    }

    fun translateGrade(rawGrade: String, collectionId: String): String {
        if (collectionId == "ara-bukhari" || collectionId == "ara-muslim") {
            return "صحيح"
        }
        val normalized = rawGrade.trim().lowercase()
        if (normalized.isEmpty()) return "حديث شريف"
        return when {
            normalized.contains("sahih - bukhari and muslim") -> "متفق عليه"
            normalized == "sahih" || normalized == "saheeh" -> "صحيح"
            normalized.contains("hasan sahih") -> "حسن صحيح"
            normalized.contains("sahih lighairihi") -> "صحيح لغيره"
            normalized.contains("hasan lighairihi") -> "حسن لغيره"
            normalized.contains("isnaad sahih") -> "إسناده صحيح"
            normalized.contains("isnaad hasan") -> "إسناده حسن"
            normalized == "hasan" -> "حسن"
            normalized.contains("daif jiddan") -> "ضعيف جداً"
            normalized.contains("daif") || normalized.contains("da'eef") -> "ضعيف"
            normalized.contains("mawdu") -> "موضوع"
            normalized.contains("maqtu") -> "مقطوع"
            normalized.contains("sahih") -> "صحيح"
            normalized.contains("hasan") -> "حسن"
            else -> "حديث شريف"
        }
    }
}
