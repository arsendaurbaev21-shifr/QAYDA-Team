package kz.sapar

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay

// Таныстыру экраны бір рет көрсетіледі. Түрткенде бірден жабылады.
@Composable
fun LaunchScreen(close: () -> Unit) {
    val entry = remember { Animatable(0f) }
    val exit = remember { Animatable(1f) }
    // Кіріспе экран ашылғанда анимацияны бастаймыз. Соңында close() негізгі экранға өткізеді.
    LaunchedEffect(Unit) {
        entry.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        delay(780)
        exit.animateTo(0f, tween(240))
        close()
    }
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = exit.value }
        .background(Brush.verticalGradient(listOf(Color(0xFF1C1748), Color(0xFF42329B), Color(0xFF171338))))
        .clickable(onClickLabel = "Өткізу", onClick = close), contentAlignment = Alignment.Center) {
        // Компас айналасындағы шеңберлер экран еніне бейімделеді.
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension
            val centerPoint = Offset(size.width / 2, size.height * .43f)
            for (n in 1..4) {
                drawCircle(Color.White.copy(alpha = .09f), r * (.15f + .15f * n), centerPoint, style = Stroke(1.dp.toPx()))
            }
            val route = Path().apply {
                moveTo(-30f, size.height * .78f)
                cubicTo(size.width * .25f, size.height * .95f, size.width * .82f,
                    size.height * .61f, size.width + 40f, size.height * .76f)
            }
            drawPath(route, Color(0x99CCC6FF), style = Stroke(1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 6.dp.toPx()))))
            drawCircle(Sun, 5.dp.toPx(), Offset(size.width * .8f, size.height * .21f))
            drawCircle(Color(0xFFDDD9FF), 3.dp.toPx(), Offset(size.width * .17f, size.height * .32f))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(R.drawable.qayda_sign), null, Modifier.size(108.dp).graphicsLayer {
                scaleX = .78f + .22f * entry.value
                scaleY = scaleX
                rotationZ = -24 * (1 - entry.value)
            })
            Column(Modifier.graphicsLayer {
                alpha = entry.value
                translationY = 32 * (1 - entry.value)
            }, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("QAYDA", color = Color.White, fontWeight = FontWeight.Black, fontSize = 40.sp,
                    letterSpacing = 4.sp, modifier = Modifier.padding(top = 14.dp))
                Text("Әлемді аш. Сапарыңды жоспарла.", color = Color(0xFFDDD9FF), fontSize = 15.sp,
                    modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}
