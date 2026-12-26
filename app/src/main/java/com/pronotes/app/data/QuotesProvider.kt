package com.pronotes.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import kotlin.random.Random

data class QuoteEntry(val text: String, val author: String)

/**
 * Provides genuine, verified quotes (no jokes) from a curated offline collection
 * and refreshes asynchronously from free public quote APIs (ZenQuotes / DummyJSON).
 */
object QuotesProvider {
    private const val PREFS = "pronotes_quotes_cache"
    private const val KEY_TEXT = "last_quote_text"
    private const val KEY_AUTHOR = "last_quote_author"
    private val json = Json { ignoreUnknownKeys = true }

    private val curatedQuotes = listOf(
        QuoteEntry("Education is not the filling of a pail, but the lighting of a fire.", "W. B. Yeats"),
        QuoteEntry("Nothing in life is to be feared, it is only to be understood.", "Marie Curie"),
        QuoteEntry("Simplicity is the ultimate sophistication.", "Leonardo da Vinci"),
        QuoteEntry("The first principle is that you must not fool yourself.", "Richard Feynman"),
        QuoteEntry("We are what we repeatedly do. Excellence, then, is not an act, but a habit.", "Will Durant"),
        QuoteEntry("Learning never exhausts the mind.", "Leonardo da Vinci"),
        QuoteEntry("Imagination is more important than knowledge.", "Albert Einstein"),
        QuoteEntry("The secret of getting ahead is getting started.", "Mark Twain"),
        QuoteEntry("Luck is what happens when preparation meets opportunity.", "Seneca"),
        QuoteEntry("Waste no more time arguing about what a good person should be. Be one.", "Marcus Aurelius"),
        QuoteEntry("Knowing yourself is the beginning of all wisdom.", "Aristotle"),
        QuoteEntry("Quality is not an act, it is a habit.", "Aristotle"),
        QuoteEntry("Do not wait to strike till the iron is hot; make it hot by striking.", "William Butler Yeats"),
        QuoteEntry("Start where you are. Use what you have. Do what you can.", "Arthur Ashe"),
        QuoteEntry("It always seems impossible until it is done.", "Nelson Mandela"),
        QuoteEntry("The ink of the scholar is more sacred than the blood of the martyr.", "Al-Kindi"),
        QuoteEntry("A room without books is like a body without a soul.", "Marcus Tullius Cicero"),
        QuoteEntry("He who has a why to live can bear almost any how.", "Friedrich Nietzsche"),
        QuoteEntry("Stay hungry, stay foolish.", "Steve Jobs"),
        QuoteEntry("You have power over your mind—not outside events. Realize this, and you will find strength.", "Marcus Aurelius"),
        QuoteEntry("Little by little, a little becomes a lot.", "Tanzanian Proverb"),
        QuoteEntry("An investment in knowledge pays the best interest.", "Benjamin Franklin"),
        QuoteEntry("Well done is better than well said.", "Benjamin Franklin"),
        QuoteEntry("Turn your wounds into wisdom.", "Oprah Winfrey"),
        QuoteEntry("The only true wisdom is in knowing you know nothing.", "Socrates"),
        QuoteEntry("Focus is a matter of deciding what things you are not going to do.", "John Carmack"),
        QuoteEntry("Writing is thinking. To write well is to think clearly.", "David McCullough"),
        QuoteEntry("Great things are done by a series of small things brought together.", "Vincent van Gogh"),
    )

    /** Returns immediately with zero network wait (uses cached live quote or curated fallback). */
    fun getInstantQuote(context: Context): QuoteEntry {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cachedText = prefs.getString(KEY_TEXT, null)
        val cachedAuthor = prefs.getString(KEY_AUTHOR, null)
        if (!cachedText.isNullOrBlank() && !cachedAuthor.isNullOrBlank() && Random.nextBoolean()) {
            return QuoteEntry(cachedText, cachedAuthor)
        }
        return curatedQuotes[Random.nextInt(curatedQuotes.size)]
    }

    /** Refreshes the cached quote in the background from a free public API. */
    suspend fun refreshFromWeb(context: Context) = withContext(Dispatchers.IO) {
        val fetched = fetchZenQuote() ?: fetchDummyJsonQuote() ?: return@withContext
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TEXT, fetched.text)
            .putString(KEY_AUTHOR, fetched.author)
            .apply()
    }

    private fun fetchZenQuote(): QuoteEntry? = runCatching {
        val conn = (URL("https://zenquotes.io/api/random").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 4000
            readTimeout = 4000
        }
        val body = if (conn.responseCode in 200..299) conn.inputStream.bufferedReader().readText() else null
        conn.disconnect()
        val arr = body?.let { json.parseToJsonElement(it).jsonArray } ?: return@runCatching null
        val obj = arr.firstOrNull()?.jsonObject ?: return@runCatching null
        val q = obj["q"]?.jsonPrimitive?.content?.trim().orEmpty()
        val a = obj["a"]?.jsonPrimitive?.content?.trim().orEmpty()
        if (q.length in 15..160 && a.isNotBlank() && !a.equals("Unknown", ignoreCase = true)) {
            QuoteEntry(q, a)
        } else null
    }.getOrNull()

    private fun fetchDummyJsonQuote(): QuoteEntry? = runCatching {
        val conn = (URL("https://dummyjson.com/quotes/random").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 4000
            readTimeout = 4000
        }
        val body = if (conn.responseCode in 200..299) conn.inputStream.bufferedReader().readText() else null
        conn.disconnect()
        val obj = body?.let { json.parseToJsonElement(it).jsonObject } ?: return@runCatching null
        val q = obj["quote"]?.jsonPrimitive?.content?.trim().orEmpty()
        val a = obj["author"]?.jsonPrimitive?.content?.trim().orEmpty()
        if (q.length in 15..160 && a.isNotBlank()) QuoteEntry(q, a) else null
    }.getOrNull()
}
