package tw.edu.pu.csim.tcyang.s1142390

import android.content.Context
import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PaintingStyle.Companion.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role.Companion.Image
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import tw.edu.pu.csim.tcyang.s1142390.ui.theme.S1142390Theme
import kotlin.io.path.Path
import kotlin.io.path.moveTo
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import android.graphics.Paint
import android.provider.ContactsContract.CommonDataKinds.Website.URL
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.apply
import kotlin.math.max
import kotlin.math.min

import androidx.compose.foundation.Image

import androidx.compose.ui.res.painterResource
import androidx.annotation.DrawableRes

enum class AnimalType(
    val displayName: String,
    val targetKey: String,
    val leftChar: String,
    val rightChar: String,
    val bgColor: Color,
    @DrawableRes val drawableRes: Int
) {
    FISH("幸福魚 (fish)", "fish", "幸", "福", Color(0xFF9AD0EC), R.drawable.fish),
    SHEEP("喜樂羊 (sheep)", "sheep", "喜", "樂", Color(0xFFF39DA2), R.drawable.sheep),
    DOVE("平安鴿 (dove)", "dove", "平", "安", Color(0xFFE6951D), R.drawable.dove)
}

data class DrawnStroke(
    val points: List<Offset>
)

data class RecognitionResult(
    val label: String,
    val score: Double?
)

object AutoDrawRecognizer {
    // 若有自建或課程後端轉接網址，可改為該網址
    private const val MODEL_URL =
        "https://router.huggingface.co/hf-inference/models/zxx-Zsym-x-autodraw"

    suspend fun recognize(
        pngBytes: ByteArray,
        hfToken: String? = null
    ): Result<RecognitionResult> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(MODEL_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 30_000
                doOutput = true
                setRequestProperty("Content-Type", "image/png")
                setRequestProperty("Accept", "application/json")
                if (!hfToken.isNullOrBlank()) {
                    setRequestProperty("Authorization", "Bearer $hfToken")
                }
            }

            conn.outputStream.use { out ->
                out.write(pngBytes)
                out.flush()
            }

            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()

            if (code !in 200..299) {
                error("HTTP $code: $body")
            }

            parseRecognitionResponse(body)
        }
    }

    private fun parseRecognitionResponse(raw: String): RecognitionResult {
        val trimmed = raw.trim()
        if (trimmed.startsWith("[")) {
            val arr = JSONArray(trimmed)
            if (arr.length() > 0) {
                val first = arr.getJSONObject(0)
                return RecognitionResult(
                    label = first.optString("label", "unknown"),
                    score = if (first.has("score")) first.optDouble("score") else null
                )
            }
        } else if (trimmed.startsWith("{")) {
            val obj = JSONObject(trimmed)
            if (obj.has("label")) {
                return RecognitionResult(
                    label = obj.optString("label", "unknown"),
                    score = if (obj.has("score")) obj.optDouble("score") else null
                )
            }
        }
        error("無法解析辨識回應: $raw")
    }
}

fun strokesToPngBytes(
    strokes: List<DrawnStroke>,
    currentPoints: List<Offset>,
    canvasSize: Int = 256
): ByteArray {
    val allStrokes = buildList {
        addAll(strokes)
        if (currentPoints.size > 1) add(DrawnStroke(currentPoints))
    }

    var minX = Float.POSITIVE_INFINITY
    var minY = Float.POSITIVE_INFINITY
    var maxX = Float.NEGATIVE_INFINITY
    var maxY = Float.NEGATIVE_INFINITY

    allStrokes.forEach { stroke ->
        stroke.points.forEach { p ->
            minX = min(minX, p.x)
            minY = min(minY, p.y)
            maxX = max(maxX, p.x)
            maxY = max(maxY, p.y)
        }
    }

    val bitmap = Bitmap.createBitmap(canvasSize, canvasSize, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    canvas.drawColor(android.graphics.Color.WHITE)

    if (minX.isFinite() && maxX > minX && maxY > minY) {
        val pad = canvasSize * 0.12f
        val boxW = maxX - minX
        val boxH = maxY - minY
        val scale = min((canvasSize - pad * 2f) / boxW, (canvasSize - pad * 2f) / boxH)
        val offsetX = (canvasSize - boxW * scale) / 2f - minX * scale
        val offsetY = (canvasSize - boxH * scale) / 2f - minY * scale

        val paint = Paint().apply {
            color = android.graphics.Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 12f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            isAntiAlias = true
        }

        allStrokes.forEach { stroke ->
            if (stroke.points.size > 1) {
                val path = android.graphics.Path().apply {
                    val p0 = stroke.points.first()
                    moveTo(p0.x * scale + offsetX, p0.y * scale + offsetY)
                    for (i in 1 until stroke.points.size) {
                        val p = stroke.points[i]
                        lineTo(p.x * scale + offsetX, p.y * scale + offsetY)
                    }
                }
                canvas.drawPath(path, paint)
            }
        }
    }

    return ByteArrayOutputStream().use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        out.toByteArray()
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    ExamScreen(
                        modifier = Modifier.padding(paddingValues = innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun ExamScreen(modifier: Modifier = Modifier) {
    AnimalDoodleScreen(modifier = modifier)
}

@Composable
fun AnimalDoodleScreen(modifier: Modifier = Modifier) {
    val animals = remember {
        listOf(AnimalType.FISH, AnimalType.SHEEP, AnimalType.DOVE)
    }
    var selectedAnimal by remember { mutableStateOf(AnimalType.FISH) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val strokes = remember { mutableStateListOf<DrawnStroke>() }
    var currentPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var feedbackMessage by remember { mutableStateOf("請先塗鴉") }
    var isRecognizing by remember { mutableStateOf(false) }

    fun clearCanvas() {
        strokes.clear()
        currentPoints = emptyList()
        feedbackMessage = "請先塗鴉"
    }

    fun recognizeDrawing() {
        val totalPoints = strokes.sumOf { it.points.size } + currentPoints.size
        if (totalPoints < 8) {
            feedbackMessage = "請先塗鴉"
            return
        }
        if (isRecognizing) return

        isRecognizing = true
        feedbackMessage = "辨識中..."
        val snapshotStrokes = strokes.toList()
        val snapshotCurrent = currentPoints.toList()
        val targetAnimal = selectedAnimal

        coroutineScope.launch {
            val pngBytes = strokesToPngBytes(snapshotStrokes, snapshotCurrent)
            val result = AutoDrawRecognizer.recognize(
                pngBytes = pngBytes,
                hfToken = null // 若需要驗證可填入 Hugging Face Token
            )
            isRecognizing = false

            result.onSuccess { r ->
                val isCorrect = r.label.lowercase().contains(targetAnimal.targetKey)
                val verdict = if (isCorrect) "答對" else "答錯"
                val scoreText = r.score?.let { " (${(it * 100).toInt()}%)" } ?: ""
                feedbackMessage = "辨識：${r.label}$scoreText｜$verdict"
            }.onFailure { err ->
                feedbackMessage = "辨識失敗：${err.message ?: "網路錯誤"}"
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFFBF7FF))
            .border(1.dp, Color(0xFF374151))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.widthIn(min = 150.dp)) {
                Text(
                    text = "動物塗鴉（陳韋宏）",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF111827)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "請畫出 ${selectedAnimal.displayName}",
                    fontSize = 15.sp,
                    color = Color(0xFF1F2937)
                )
            }

            Button(
                onClick = { recognizeDrawing() },
                enabled = !isRecognizing,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5D537B))
            ) {
                Text(if (isRecognizing) "辨識中" else "辨識", color = Color.White)
            }

            Button(
                onClick = { clearCanvas() },
                enabled = !isRecognizing,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5D537B))
            ) {
                Text("清除", color = Color.White)
            }

            Text(
                text = feedbackMessage,
                fontSize = 14.sp,
                color = Color(0xFF1F2937),
                modifier = Modifier.weight(1f)
            )
        }

        HorizontalDivider(thickness = 1.dp, color = Color(0xFFD1D5DB))

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .width(210.dp)
                    .fillMaxHeight()
                    .background(Color.White),
                contentPadding = PaddingValues(vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                itemsIndexed(animals) { index, animal ->
                    val isSelected = animal == selectedAnimal
                    AnimalRowItem(
                        animal = animal,
                        isSelected = isSelected,
                        onClick = {
                            selectedAnimal = animal
                            coroutineScope.launch {
                                listState.animateScrollToItem(index)
                            }
                        }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(12.dp)
                    .border(3.dp, Color(0xFF0018F9))
                    .background(Color(0xFFFBF7FF))
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    currentPoints = listOf(offset)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    currentPoints = currentPoints + change.position
                                },
                                onDragEnd = {
                                    if (currentPoints.isNotEmpty()) {
                                        strokes.add(DrawnStroke(currentPoints))
                                        currentPoints = emptyList()
                                    }
                                },
                                onDragCancel = {
                                    currentPoints = emptyList()
                                }
                            )
                        }
                ) {
                    val strokeStyle = Stroke(
                        width = 10f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )

                    strokes.forEach { stroke ->
                        if (stroke.points.size > 1) {
                            val path = Path().apply {
                                moveTo(stroke.points.first().x, stroke.points.first().y)
                                for (i in 1 until stroke.points.size) {
                                    lineTo(stroke.points[i].x, stroke.points[i].y)
                                }
                            }
                            drawPath(path = path, color = Color.Black, style = strokeStyle)
                        }
                    }

                    if (currentPoints.size > 1) {
                        val activePath = Path().apply {
                            moveTo(currentPoints.first().x, currentPoints.first().y)
                            for (i in 1 until currentPoints.size) {
                                lineTo(currentPoints[i].x, currentPoints[i].y)
                            }
                        }
                        drawPath(path = activePath, color = Color.Black, style = strokeStyle)
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFFF9FAFB),
            border = BorderStroke(1.dp, Color(0xFFD1D5DB))
        ) {
            Text(
                text = "左側上下捲動選動物｜右側自由塗鴉｜按「清除」重設畫布與提示",
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                fontSize = 12.sp,
                color = Color(0xFF4B5563)
            )
        }
    }
}

@Composable
fun AnimalRowItem(
    animal: AnimalType,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = animal.leftChar,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(20.dp)
        )

        Box(
            modifier = Modifier
                .size(124.dp)
                .clip(CircleShape)
                .background(animal.bgColor)
                .border(
                    width = if (isSelected) 3.dp else 1.5.dp,
                    color = if (isSelected) Color(0xFF0B57D0) else Color(0xFF1F2937),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = animal.drawableRes),
                contentDescription = animal.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Text(
            text = animal.rightChar,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(20.dp)
        )
    }
}

@Composable
fun AnimalArtwork(animal: AnimalType) {
    Canvas(modifier = Modifier.size(96.dp)) {
        val stroke = Stroke(width = 4f)
        when (animal) {
            AnimalType.FISH -> {
                drawOval(
                    color = Color(0xFFF7B500),
                    topLeft = Offset(size.width * 0.10f, size.height * 0.28f),
                    size = Size(size.width * 0.65f, size.height * 0.44f)
                )
                drawOval(
                    color = Color(0xFF1F2937),
                    topLeft = Offset(size.width * 0.10f, size.height * 0.28f),
                    size = Size(size.width * 0.65f, size.height * 0.44f),
                    style = stroke
                )
                val tail = Path().apply {
                    moveTo(size.width * 0.72f, size.height * 0.50f)
                    lineTo(size.width * 0.96f, size.height * 0.28f)
                    lineTo(size.width * 0.90f, size.height * 0.50f)
                    lineTo(size.width * 0.96f, size.height * 0.72f)
                    close()
                }
                drawPath(tail, color = Color(0xFFF7B500))
                drawPath(tail, color = Color(0xFF1F2937), style = stroke)
                drawCircle(
                    color = Color(0xFF1F2937),
                    radius = 6f,
                    center = Offset(size.width * 0.26f, size.height * 0.45f)
                )
            }

            AnimalType.SHEEP -> {
                drawCircle(
                    color = Color.White,
                    radius = size.minDimension * 0.34f,
                    center = Offset(size.width * 0.56f, size.height * 0.52f)
                )
                drawCircle(
                    color = Color(0xFF1F2937),
                    radius = size.minDimension * 0.34f,
                    center = Offset(size.width * 0.56f, size.height * 0.52f),
                    style = stroke
                )
                val face = Path().apply {
                    moveTo(size.width * 0.38f, size.height * 0.48f)
                    lineTo(size.width * 0.16f, size.height * 0.56f)
                    lineTo(size.width * 0.26f, size.height * 0.78f)
                    lineTo(size.width * 0.48f, size.height * 0.74f)
                    close()
                }
                drawPath(face, color = Color(0xFFF7E396))
                drawPath(face, color = Color(0xFF1F2937), style = stroke)
                drawCircle(
                    color = Color(0xFF1F2937),
                    radius = 5.5f,
                    center = Offset(size.width * 0.30f, size.height * 0.62f)
                )
            }

            AnimalType.DOVE -> {
                val dove = Path().apply {
                    moveTo(size.width * 0.15f, size.height * 0.55f)
                    quadraticTo(size.width * 0.42f, size.height * 0.45f, size.width * 0.50f, size.height * 0.18f)
                    quadraticTo(size.width * 0.64f, size.height * 0.34f, size.width * 0.88f, size.height * 0.24f)
                    quadraticTo(size.width * 0.78f, size.height * 0.52f, size.width * 0.82f, size.height * 0.74f)
                    quadraticTo(size.width * 0.62f, size.height * 0.72f, size.width * 0.54f, size.height * 0.90f)
                    quadraticTo(size.width * 0.40f, size.height * 0.72f, size.width * 0.15f, size.height * 0.55f)
                    close()
                }
                drawPath(dove, color = Color(0xFFC81E1E))
                drawPath(dove, color = Color(0xFF1F2937), style = stroke)
            }
        }
    }
}