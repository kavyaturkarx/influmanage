package com.example.feature.splash

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.design.ChampagneGold
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onFinished: () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 480),
        label = "splash_alpha"
    )

    LaunchedEffect(Unit) {
        visible = true
        delay(1300L)
        onFinished()
    }

    val splashBackground = Color(0xFF151513)
    val splashWordmark = Color(0xFFF3F1EB)
    val splashSubtitle = Color(0xFFAAA79F)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(splashBackground)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.alpha(alpha),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_influmanage_mark),
                contentDescription = "INFLUMANAGE logo",
                modifier = Modifier
                    .size(92.dp)
                    .clip(RoundedCornerShape(22.dp))
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "INFLUMANAGE",
                style = MaterialTheme.typography.headlineLarge.copy(
                    letterSpacing = 3.2.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = splashWordmark
            )
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .height(1.5.dp)
                    .background(ChampagneGold)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Create. Manage. Grow.",
                style = MaterialTheme.typography.bodyMedium.copy(
                    letterSpacing = 1.2.sp
                ),
                color = splashSubtitle
            )
        }
    }
}
