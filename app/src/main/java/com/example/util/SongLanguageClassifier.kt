package com.example.util

import com.example.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

enum class SongLanguage(val displayName: String) {
    HINDI("Hindi"),
    BHOJPURI("Bhojpuri"),
    NEPALI("Nepali"),
    ENGLISH("English"),
    OTHER("Other");

    companion object {
        val PRIMARY_FOLDERS = listOf(HINDI, BHOJPURI, NEPALI, ENGLISH)

        fun fromName(name: String?): SongLanguage? {
            if (name.isNullOrBlank()) return null
            return entries.firstOrNull {
                it.name.equals(name, ignoreCase = true) ||
                    it.displayName.equals(name, ignoreCase = true)
            }
        }
    }
}

object SongLanguageClassifier {

    const val LANGUAGES_ROOT_FOLDER_NAME = "Languages"

    private data class CachedSongLanguage(
        val title: String,
        val artist: String,
        val album: String,
        val folder: String,
        val genre: String,
        val language: SongLanguage
    )

    // Thread-safe O(1) cache so already-classified songs are never re-tokenized on scans or UI updates
    private val autoLanguageCache = ConcurrentHashMap<Long, CachedSongLanguage>(512)

    private val GENERIC_MEDIA_WORDS = hashSetOf(
        "new", "song", "songs", "video", "videos", "audio", "official", "full",
        "hd", "4k", "mp3", "wav", "flac", "aac", "m4a", "ogg", "opus", "dj",
        "remix", "version", "status", "ringtone", "lyrical", "lyrics", "track",
        "music", "latest", "hit", "hits", "superhit", "super", "best", "top",
        "collection", "jukebox", "mashup", "lofi", "slowed", "reverb", "bass",
        "boosted", "cover", "unplugged", "live", "ft", "feat", "featuring"
    )

    // --- Devanagari markers ---
    private val NEPALI_DEVA_MARKERS = arrayOf(
        "नेपाली", "नेपाल", "तिमी", "तिम्रो", "तिमीलाई", "मलाई", "मेरो", "माया", "मायालु",
        "रमाइलो", "दोहोरी", "लोक दोहोरी", "आधुनिक", "सम्झना", "पिरती", "चौतारी",
        "काठमाण्डौ", "काठमाडौ", "पोखरा", "बिर्सन", "साँझ", "साथी", "नयाँ", "हजुर",
        "कस्तो", "जता", "छैन", "थियो", "गर्छु", "गरेको", "भन्छन्", "मनमा", "आँसु",
        "छु", "हुँ", "छौं", "गर्दै", "मुटु", "झल्को", "बिहानी", "फर्केर", "मिठो"
    )

    private val BHOJPURI_DEVA_MARKERS = arrayOf(
        "भोजपुरी", "पिया", "तोहार", "तोहरा", "हमार", "हमरा", "सइयां", "सईया", "बलम",
        "बलमुआ", "भौजी", "देवर", "देवरवा", "लहंगा", "लहँगा", "छठ", "खेसारी",
        "पवन सिंह", "शिल्पी राज", "शिल्पी", "नीलकमल", "कल्लू", "निरहुआ", "आम्रपाली",
        "काजल", "अक्षरा", "रितेश", "प्रमोद प्रेमी", "गुंजन", "अंकुश", "अरविंद",
        "भतार", "जवानी", "चोली", "साड़ी", "कमरिया", "सजनवा", "दुलहिन", "बबुआ",
        "कइसन", "गवनवा", "कलकतिया", "नथुनिया", "राजा जी", "लॉलीपॉप", "नईया",
        "बिचे", "अर्केस्ट्रा", "पचरा", "बोलबम", "गईल", "अईल", "बानी", "खातिर", "एवं"
    )

    private val HINDI_DEVA_MARKERS = arrayOf(
        "हिंदी", "हिन्दी", "दिल", "दिलका", "प्यार", "इश्क", "मोहब्बत", "जिंदगी",
        "ज़िंदगी", "आशिकी", "बेवफा", "तेरा", "तेरी", "तेरे", "मेरा", "मेरी", "मेरे",
        "तुम", "तुमसे", "तुम्हारे", "तुमको", "कैसे", "क्यों", "अरिजीत", "जुबिन",
        "नेहा कक्कड़", "कुमार सानू", "उदित", "अलका", "श्रेया", "सोनू निगम", "लता",
        "किशोर", "रफी", "बॉलीवुड", "गजल", "ग़ज़ल", "सजदा", "खुदा", "तन्हाई",
        "चाहत", "धड़कन", "मिलके", "हाल", "सांसों", "आँखें", "आंखों", "सपना",
        "याद", "यादें", "जुदाई", "बारिश", "मौसम", "चाँद", "दीवाना", "मस्त",
        "कब", "तक", "हैं", "हूँ", "नहीं", "साथ", "अधूरा", "इंतज़ार", "हमसफर"
    )

    // --- Romanized token sets (fast O(1) lookup) ---
    private val NEPALI_TOKENS = hashSetOf(
        "nepali", "nepal", "timro", "mero", "timi", "timilai", "malai", "maya",
        "mayalu", "ramailo", "dohori", "adhunik", "samjhana", "pirati", "chautari",
        "pokhara", "kathmandu", "birano", "saathi", "bhayo", "chha", "chhu",
        "hunchha", "chhaina", "hoina", "garne", "garchhu", "mutu", "jhalko",
        "farkera", "pharkera", "manma", "hridaya", "bihani", "rato", "kaalo",
        "mitho", "sano", "thulo", "kasto", "kata", "tyo", "hajur", "aankha",
        "aanshu", "sansar", "baato", "bato", "gaau", "gau", "pahad", "himal",
        "prakash", "saput", "melina", "sajjan", "vaidya", "bishnu", "majhi",
        "pashupati", "sharma", "badri", "pangeni", "kharel", "swoopna", "suman",
        "trishna", "gurung", "almoda", "raju", "lama", "bipul", "chettri",
        "narayan", "gopal", "samikshya", "adhikari", "elina", "chauhan",
        "kutumba", "nepathya", "bhanne", "khushi"
    )

    private val NEPALI_PHRASES = arrayOf(
        "lok dohori", "nepali song", "nepali lok", "prakash saput", "melina rai",
        "sajjan raj", "bishnu majhi", "swoopna suman", "trishna gurung",
        "bipul chettri", "narayan gopal", "samikshya adhikari", "elina chauhan",
        "pashupati sharma", "badri pangeni", "pramod kharel", "1974 ad"
    )

    private val BHOJPURI_TOKENS = hashSetOf(
        "bhojpuri", "piya", "tohar", "tohara", "tohra", "hamar", "hamara", "hamra",
        "sainya", "saiya", "saiyan", "balam", "balamu", "balamua", "bhauji",
        "bhaujai", "devar", "devara", "devarwa", "lahanga", "lehenga", "chhath",
        "bhatar", "kamariya", "nathuniya", "lollypop", "lollipop", "lagavelu",
        "kaisan", "sajanwa", "gawanwa", "kalkatiya", "pachra", "bolbam", "birha",
        "arkestra", "khesari", "pawan", "shilpi", "neelkamal", "nirahua", "kallu",
        "arvind", "akela", "ritesh", "pandey", "pramod", "premi", "gunjan",
        "ankush", "akshara", "amrapali", "kajal", "raghwani", "awdhesh", "samar",
        "antara", "gori", "choli", "sadi", "saree", "dulhin", "babua", "jawani",
        "naiya", "biche", "jhulaniya", "balma", "marad", "laika", "laiki"
    )

    private val BHOJPURI_PHRASES = arrayOf(
        "bhojpuri song", "khesari lal", "pawan singh", "shilpi raj", "neelkamal singh",
        "ritesh pandey", "pramod premi", "arvind akela", "ankush raja", "akshara singh",
        "kajal raghwani", "amrapali dubey", "awdhesh premi", "samar singh", "antara singh",
        "raja ji", "lollypop lagelu", "lollypop lagavelu", "bol bam"
    )

    private val HINDI_TOKENS = hashSetOf(
        "hindi", "bollywood", "dil", "dilka", "dilko", "tum", "tumse", "tumko",
        "tumhara", "tumhare", "mera", "meri", "mere", "tera", "teri", "tere",
        "pyaar", "pyar", "ishq", "mohabbat", "muhabbat", "zindagi", "jindagi",
        "aashiqui", "ashiqui", "bewafa", "kaise", "kyun", "kyu", "khuda", "sanam",
        "jaanu", "jaan", "milke", "haal", "humsafar", "hum", "humko", "humne",
        "aankhon", "aankhen", "ankhon", "sapna", "sapne", "dhadkan", "judai",
        "yaad", "yaadein", "yadein", "bhool", "chahat", "gham", "barish", "baarish",
        "mausam", "chand", "chaand", "taare", "tare", "zara", "halka", "rang",
        "diwana", "deewana", "deewani", "mast", "masti", "naach", "nach", "raat",
        "subah", "shaam", "sham", "pal", "lamhe", "lamha", "khwaab", "khwab",
        "safar", "manzil", "duniya", "rishta", "waada", "wada", "kasam", "sath",
        "saath", "adhura", "adhuri", "intezaar", "intezar", "mohabbatein", "naina",
        "naino", "bin", "bina", "kuch", "khabar", "tujhe", "tujhse", "tujhko",
        "mujhe", "mujhko", "mujhse", "humdum", "dildar", "pardesi", "mehboob",
        "mehbooba", "shayar", "shayari", "ghazal", "qawwali", "bhajan", "aarti",
        "chalisa", "hanuman", "krishna", "radha", "main", "mein", "hoon", "hain",
        "nahi", "nahin", "kya", "kab", "jab", "agar", "magar", "lekin", "suno",
        "dekho", "chalo", "aaja", "jaana", "jana", "khoya", "khoyi", "pagal",
        "arijit", "jubin", "atif", "shreya", "ghoshal", "sonu", "nigam", "sanu",
        "udit", "narayan", "alka", "yagnik", "kishore", "lata", "mangeshkar",
        "rafi", "asha", "bhosle", "neha", "kakkar", "badshah", "honey", "raftaar",
        "armaan", "darshan", "raval", "vishal", "mishra", "mithoon", "pritam",
        "rahman", "rahat", "fateh", "nusrat", "shaan", "sunidhi", "mohit",
        "chauhan", "anuv", "jain", "praak", "himesh", "tulsi", "palak",
        "shahrukh", "salman", "aamir", "hrithik", "ranbir", "tseries"
    )

    private val HINDI_PHRASES = arrayOf(
        "hindi song", "bollywood", "arijit singh", "jubin nautiyal", "atif aslam",
        "shreya ghoshal", "sonu nigam", "kumar sanu", "udit narayan", "alka yagnik",
        "kishore kumar", "lata mangeshkar", "mohammed rafi", "neha kakkar",
        "yo yo honey", "a r rahman", "rahat fateh", "nusrat fateh", "b praak",
        "darshan raval", "armaan malik", "vishal mishra", "mohit chauhan",
        "main hoon na", "shahrukh khan", "t-series", "zee music"
    )

    private val ENGLISH_TOKENS = hashSetOf(
        "english", "the", "and", "you", "your", "youre", "with", "for", "from",
        "this", "that", "what", "when", "where", "why", "who", "love", "heart",
        "night", "nights", "baby", "girl", "boy", "life", "time", "never",
        "always", "forever", "away", "back", "home", "down", "into", "over",
        "under", "only", "just", "like", "know", "feel", "want", "need", "miss",
        "dream", "dreams", "fire", "rain", "star", "stars", "light", "dark",
        "broken", "alone", "dance", "party", "world", "stay", "gone", "without",
        "someone", "something", "everything", "nothing", "beautiful", "tonight",
        "yesterday", "tomorrow", "heaven", "hell", "angel", "devil", "eyes",
        "tears", "smile", "mind", "soul", "ghost", "shadow", "summer", "winter",
        "ocean", "sky", "fly", "falling", "fall", "faded", "believer", "thunder",
        "perfect", "shape", "closer", "memories", "attention", "blinding",
        "ed", "sheeran", "taylor", "swift", "justin", "bieber", "billie",
        "eilish", "weeknd", "eminem", "drake", "ariana", "grande", "dua", "lipa",
        "alan", "walker", "marshmello", "chainsmokers", "imagine", "dragons",
        "coldplay", "charlie", "puth", "shawn", "mendes", "bruno", "mars",
        "katy", "perry", "rihanna", "adele", "selena", "gomez", "linkin", "park",
        "western", "pop", "rock", "edm", "hiphop", "country", "jazz", "rnb"
    )

    private val ENGLISH_PHRASES = arrayOf(
        "english song", "taylor swift", "ed sheeran", "justin bieber", "billie eilish",
        "the weeknd", "ariana grande", "dua lipa", "alan walker", "imagine dragons",
        "charlie puth", "shawn mendes", "bruno mars", "katy perry", "selena gomez",
        "linkin park", "the chainsmokers", "hip hop"
    )

    fun classify(song: Song, manualOverride: String? = null): SongLanguage {
        SongLanguage.fromName(manualOverride)?.let { return it }

        val cached = autoLanguageCache[song.id]
        if (cached != null &&
            cached.title == song.title &&
            cached.artist == song.artist &&
            cached.album == song.album &&
            cached.folder == song.folder &&
            cached.genre == song.genre
        ) {
            return cached.language
        }

        val detected = classifyUncached(song)
        if (autoLanguageCache.size > 10_000) {
            autoLanguageCache.clear()
        }
        autoLanguageCache[song.id] = CachedSongLanguage(
            title = song.title,
            artist = song.artist,
            album = song.album,
            folder = song.folder,
            genre = song.genre,
            language = detected
        )
        return detected
    }

    private fun classifyUncached(song: Song): SongLanguage {
        val title = song.title.trim()
        val artist = song.artist.trim()
        val album = song.album.trim()
        val folder = song.folder.trim()
        val genre = song.genre.trim()

        var hasDevanagari = false
        var hasOtherRegionalScript = false

        fun scanScript(s: String) {
            for (i in 0 until s.length) {
                val code = s[i].code
                if (code in 0x0900..0x097F) {
                    hasDevanagari = true
                } else if (code in 0x0980..0x0D7F || code in 0x0600..0x06FF) {
                    hasOtherRegionalScript = true
                }
            }
        }
        scanScript(title)
        scanScript(artist)
        scanScript(album)

        val lowerTitle = title.lowercase()
        val lowerArtist = artist.lowercase()
        val lowerAlbum = album.lowercase()
        val lowerFolder = folder.lowercase()
        val lowerGenre = genre.lowercase()

        if (hasOtherRegionalScript && !hasDevanagari) {
            fun anyContains(word: String): Boolean {
                return lowerTitle.contains(word) ||
                    lowerArtist.contains(word) ||
                    lowerAlbum.contains(word) ||
                    lowerFolder.contains(word) ||
                    lowerGenre.contains(word)
            }
            if (anyContains("hindi")) return SongLanguage.HINDI
            if (anyContains("bhojpuri")) return SongLanguage.BHOJPURI
            if (anyContains("nepali")) return SongLanguage.NEPALI
            return SongLanguage.OTHER
        }

        var hindiScore = 0
        var bhojpuriScore = 0
        var nepaliScore = 0
        var englishScore = 0

        if (hasDevanagari) {
            for (m in NEPALI_DEVA_MARKERS) {
                if (title.contains(m) || artist.contains(m)) nepaliScore += 5
                else if (album.contains(m) || folder.contains(m) || genre.contains(m)) nepaliScore += 2
            }
            for (m in BHOJPURI_DEVA_MARKERS) {
                if (title.contains(m) || artist.contains(m)) bhojpuriScore += 5
                else if (album.contains(m) || folder.contains(m) || genre.contains(m)) bhojpuriScore += 2
            }
            for (m in HINDI_DEVA_MARKERS) {
                if (title.contains(m) || artist.contains(m)) hindiScore += 4
                else if (album.contains(m) || folder.contains(m) || genre.contains(m)) hindiScore += 2
            }
        }

        fun containsInMeta(phrase: String): Boolean {
            return lowerArtist.contains(phrase) ||
                lowerAlbum.contains(phrase) ||
                lowerFolder.contains(phrase) ||
                lowerGenre.contains(phrase)
        }

        // Phrase boosts without concatenating strings
        for (p in BHOJPURI_PHRASES) {
            if (lowerTitle.contains(p)) bhojpuriScore += 6
            else if (containsInMeta(p)) bhojpuriScore += 4
        }
        for (p in NEPALI_PHRASES) {
            if (lowerTitle.contains(p)) nepaliScore += 6
            else if (containsInMeta(p)) nepaliScore += 4
        }
        for (p in HINDI_PHRASES) {
            if (lowerTitle.contains(p)) hindiScore += 5
            else if (containsInMeta(p)) hindiScore += 3
        }
        for (p in ENGLISH_PHRASES) {
            if (lowerTitle.contains(p)) englishScore += 5
            else if (containsInMeta(p)) englishScore += 3
        }

        // Allocation-free token scanning (Title weight = 3, Artist weight = 2, Album/Folder/Genre weight = 1)
        fun scoreTokens(text: String, weight: Int) {
            val len = text.length
            if (len == 0) return
            var start = -1
            for (i in 0..len) {
                val isAlnum = i < len && ((text[i] in 'a'..'z') || (text[i] in '0'..'9'))
                if (isAlnum) {
                    if (start < 0) start = i
                } else if (start >= 0) {
                    if (i - start >= 2) {
                        val tok = text.substring(start, i)
                        if (tok !in GENERIC_MEDIA_WORDS) {
                            if (tok in BHOJPURI_TOKENS) bhojpuriScore += weight
                            if (tok in NEPALI_TOKENS) nepaliScore += if (tok == "khushi") 1 else weight
                            if (tok in HINDI_TOKENS) hindiScore += weight
                            if (tok in ENGLISH_TOKENS) englishScore += weight
                        }
                    }
                    start = -1
                }
            }
        }

        scoreTokens(lowerTitle, 3)
        scoreTokens(lowerArtist, 2)
        scoreTokens(lowerAlbum, 1)
        scoreTokens(lowerFolder, 1)
        scoreTokens(lowerGenre, 1)

        val bestIndianScore = maxOf(hindiScore, bhojpuriScore, nepaliScore)

        if (bestIndianScore > 0 && bestIndianScore >= englishScore) {
            return when {
                bhojpuriScore >= nepaliScore && bhojpuriScore >= hindiScore -> SongLanguage.BHOJPURI
                nepaliScore > bhojpuriScore && nepaliScore >= hindiScore -> SongLanguage.NEPALI
                else -> SongLanguage.HINDI
            }
        }

        if (hasDevanagari) {
            return SongLanguage.HINDI
        }

        if (englishScore >= 2) {
            return SongLanguage.ENGLISH
        }

        if (englishScore == 1 && bestIndianScore == 0) {
            return SongLanguage.ENGLISH
        }

        return SongLanguage.OTHER
    }

    /**
     * Background-thread (Dispatchers.Default) language folder builder.
     * Pre-warms uncached tracks in bounded parallel workers when the library is large,
     * checks coroutine cancellation cleanly, and uses the O(1) per-song cache.
     */
    suspend fun buildLanguageFoldersAsync(
        songs: List<Song>,
        overrides: Map<Long, String>
    ): Pair<List<Pair<String, List<Song>>>, Map<String, List<Song>>> = withContext(Dispatchers.Default) {
        if (songs.isEmpty()) {
            return@withContext SongLanguage.PRIMARY_FOLDERS.map { it.displayName to emptyList<Song>() } to
                SongLanguage.PRIMARY_FOLDERS.associate { it.displayName to emptyList<Song>() }
        }

        // Pre-warm uncached classifications across 2 background workers if library batch is sizable
        if (songs.size >= 80) {
            val mid = songs.size / 2
            coroutineScope {
                val left = async(Dispatchers.Default) {
                    for (i in 0 until mid) {
                        if ((i and 63) == 0) currentCoroutineContext().ensureActive()
                        val s = songs[i]
                        if (overrides[s.id] == null) classify(s, null)
                    }
                }
                val right = async(Dispatchers.Default) {
                    for (i in mid until songs.size) {
                        if ((i and 63) == 0) currentCoroutineContext().ensureActive()
                        val s = songs[i]
                        if (overrides[s.id] == null) classify(s, null)
                    }
                }
                left.await()
                right.await()
            }
        }

        currentCoroutineContext().ensureActive()
        buildLanguageFolders(songs, overrides)
    }

    fun buildLanguageFolders(
        songs: List<Song>,
        overrides: Map<Long, String>
    ): Pair<List<Pair<String, List<Song>>>, Map<String, List<Song>>> {
        val grouped = LinkedHashMap<SongLanguage, MutableList<Song>>(5)
        for (lang in SongLanguage.PRIMARY_FOLDERS) {
            grouped[lang] = ArrayList()
        }
        val otherList = ArrayList<Song>()

        for (song in songs) {
            val lang = classify(song, overrides[song.id])
            if (lang == SongLanguage.OTHER) {
                otherList.add(song)
            } else {
                grouped.getValue(lang).add(song)
            }
        }

        val orderedList = ArrayList<Pair<String, List<Song>>>(5)
        val folderMap = LinkedHashMap<String, List<Song>>(5)

        for ((lang, list) in grouped) {
            orderedList.add(lang.displayName to list)
            folderMap[lang.displayName] = list
        }
        if (otherList.isNotEmpty()) {
            orderedList.add(SongLanguage.OTHER.displayName to otherList)
            folderMap[SongLanguage.OTHER.displayName] = otherList
        }

        return orderedList to folderMap
    }
}
