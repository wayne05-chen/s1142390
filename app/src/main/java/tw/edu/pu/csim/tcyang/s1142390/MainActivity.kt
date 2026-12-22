package tw.edu.pu.csim.tcyang.s1142390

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

enum class AnimalType(
    val displayName: String,
    val leftChar: String,
    val rightChar: String,
    val bgColor: Color
) {
    FISH("幸福魚 (fish)", "幸", "福", Color(0xFF9AD0EC)),
    SHEEP("喜樂羊 (sheep)", "喜", "樂", Color(0xFFF39DA2)),
    DOVE("平安鴿 (dove)", "平", "安", Color(0xFFE6951D))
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
    AnimalScrollScreen(modifier = modifier)
}

@Composable
fun AnimalScrollScreen(modifier: Modifier = Modifier) {
    val animals = remember {
        listOf(AnimalType.FISH, AnimalType.SHEEP, AnimalType.DOVE)
    }
    var selectedAnimal by remember { mutableStateOf(AnimalType.FISH) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .border(1.dp, Color(0xFF374151))
    ) {
        // 頂部標題與提示列（對應圖片上方「動物塗鴉 (楊子青)」與「請畫出…」）
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFFAFAFA))
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = "動物塗鴉（陳韋宏）",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF111827)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "請畫出 ${selectedAnimal.displayName}",
                fontSize = 17.sp,
                color = Color(0xFF1F2937)
            )
        }

        HorizontalDivider(thickness = 2.dp, color = Color(0xFF374151))

        // 可上下捲動與觸控的動物清單
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(48.dp),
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

        // 底部狀態列
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFFF9FAFB),
            border = BorderStroke(1.dp, Color(0xFFD1D5DB))
        ) {
            Text(
                text = "上下捲動或點選動物以切換｜目前：${selectedAnimal.displayName}",
                modifier = Modifier.padding(10.dp),
                fontSize = 13.sp,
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
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = animal.leftChar,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(28.dp)
        )

        Box(
            modifier = Modifier
                .size(180.dp)
                .clip(CircleShape)
                .background(animal.bgColor)
                .border(
                    width = if (isSelected) 4.dp else 2.dp,
                    color = if (isSelected) Color(0xFF0B57D0) else Color(0xFF1F2937),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            AnimalArtwork(animal = animal)
        }

        Text(
            text = animal.rightChar,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(28.dp)
        )
    }
}

@Composable
fun AnimalArtwork(animal: AnimalType) {
    Canvas(modifier = Modifier.size(136.dp)) {
        val stroke = Stroke(width = 5f)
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
                    radius = 8f,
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
                    radius = 7f,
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