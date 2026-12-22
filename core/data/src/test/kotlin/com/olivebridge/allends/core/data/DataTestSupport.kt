package com.olivebridge.allends.core.data

import com.olivebridge.allends.core.diagnostics.DiagnosticFailure
import com.olivebridge.allends.core.diagnostics.DiagnosticReporter
import com.olivebridge.allends.core.domain.DateProvider
import com.olivebridge.allends.core.network.PublicApi
import com.olivebridge.allends.core.persistence.SnapshotStore
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CoroutineScope
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.rules.ExternalResource
import org.junit.rules.TemporaryFolder

/** 가짜 서버와 임시 폴더로 실제 저장소들을 조립한다. 오늘은 2026-11-28(UTC)이다. */
class DataFixture : ExternalResource() {
    private val folder = TemporaryFolder()
    private val server = MockWebServer()

    val reported = CopyOnWriteArrayList<DiagnosticFailure>()
    val reporter = DiagnosticReporter { reported += it }

    /** 받은 요청의 경로와 쿼리(`/v1` 은 뺀다). */
    val requests = CopyOnWriteArrayList<String>()
    val sentBodies = CopyOnWriteArrayList<String>()

    var now: Instant = Instant.parse("2026-11-28T12:00:00Z")
    var zone: ZoneId = ZoneOffset.UTC

    /** 경로별 응답. 없는 경로는 500 이다. */
    val replies = mutableMapOf<String, MockResponse>()
    var onRequest: () -> Unit = {}

    lateinit var snapshotFolder: File
    lateinit var store: SnapshotStore
    lateinit var snapshots: Snapshots
    lateinit var api: PublicApi
    val dates = DateProvider({ now }, { zone })

    override fun before() {
        folder.create()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val target = request.target.removePrefix("/v1")
                requests += target
                request.body?.let { sentBodies += it.utf8() }
                onRequest()
                return replies[target] ?: error(500, "INTERNAL_ERROR")
            }
        }
        server.start()
        api = PublicApi(server.url("").toString().trimEnd('/'), {})
        snapshotFolder = File(folder.root, "snapshots")
        store = SnapshotStore(snapshotFolder)
        snapshots = Snapshots(store, dates, reporter)
    }

    override fun after() {
        server.close()
        folder.delete()
    }

    fun file(name: String) = File(folder.root, name)

    fun today(scope: CoroutineScope) = RemoteTodayRepository(api, snapshots, reporter, scope)

    fun countries(scope: CoroutineScope) = RemoteCountryRepository(api, snapshots, reporter, scope)

    fun settings(scope: CoroutineScope) = LocalSettings(file("settings"), scope, reporter)

    fun ok(target: String, body: String) {
        replies[target] = MockResponse(body = body)
    }

    fun reject(target: String, status: Int, code: String) {
        replies[target] = error(status, code)
    }

    private fun error(status: Int, code: String) =
        MockResponse(code = status, body = """{"error":{"code":"$code","message":""}}""")
}

internal fun todayJson(date: String, iso2: String) =
    """{"date":"$date","iso2":"$iso2","cycle_no":1,"is_override":false}"""

/** 2026-12-22 의 운영 응답에서 본문만 줄인 것. */
internal val COUNTRY_JSON = """
    {"iso2":"KR","m49_region":"asia","m49_subregion":"eastern_asia",
     "stats":{"population":51600000,
      "unreached_population":{"part":487000,"total":51600000,"pct":"0.9"},
      "unreached_groups":{"part":13,"total":30,"pct":"43.3"},
      "primary_religion":"nonreligious",
      "religions":[{"key":"christianity","pct":"29.9"},{"key":"nonreligious","pct":"31.2"}],
      "fetched_at":"2026-12-20T15:37:53.934788Z"},
     "content":{"lang":"ko","body":"<b>본문</b>","prayers":["기도"],"written_on":"2026-11-26","reviewed_on":"2026-11-30"},
     "sources":["출처"],
     "photo":{"url":"https://cdn.example.com/a.jpg","width":2400,"height":1600,"photographer_name":"이름",
      "photographer_url":"https://unsplash.com/@a","source_url":"https://unsplash.com/photos/a"},
     "map":{"base":{"2x":"https://cdn.example.com/b@2x.png","3x":"https://cdn.example.com/b@3x.png"},
      "highlight":{"2x":"https://cdn.example.com/h@2x.png","3x":"https://cdn.example.com/h@3x.png"}},
     "attribution":{"text":"Data provided by Joshua Project","url":"https://joshuaproject.net"}}
""".trimIndent()

internal const val WORLD_JSON = """{"unreached_population":{"part":3,"total":8,"pct":"42.5"},
    "unreached_groups":{"part":7,"total":17,"pct":"41"},"languages_without_resources":{"part":1,"total":2,"pct":"50.0"},
    "christian_pct":"32.1","fetched_at":"2026-12-20T15:37:53+00:00"}"""
