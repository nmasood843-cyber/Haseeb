package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.EndingType
import com.example.ui.theme.AshGray
import com.example.ui.theme.CandleAmber
import com.example.ui.theme.CryptBorder
import com.example.ui.theme.CryptStone
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ParchmentBone
import com.example.ui.theme.SpectralCyan
import com.example.ui.theme.TarnishedBrass

@Composable
fun EndingScreen(
    endingType: EndingType,
    playTimeSeconds: Long,
    notesCollected: Int,
    deathsCount: Long,
    onReturnToMenu: () -> Unit
) {
    BackHandler { onReturnToMenu() }

    val artwork = when (endingType) {
        EndingType.RITUAL_SEALER -> R.drawable.img_shadow_entity
        EndingType.TRUTH_SEEKER, EndingType.SOLE_SURVIVOR -> R.drawable.img_mansion_backdrop
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianVoid)) {
        Image(
            painter = painterResource(id = artwork),
            contentDescription = endingType.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ObsidianVoid.copy(alpha = 0.65f),
                            ObsidianVoid.copy(alpha = 0.78f),
                            ObsidianVoid.copy(alpha = 0.98f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = endingType.subtitle.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = CandleAmber,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = endingType.title,
                style = MaterialTheme.typography.displayMedium,
                color = ParchmentBone,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))

            Surface(
                color = CryptStone.copy(alpha = 0.92f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .border(1.dp, CryptBorder, RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Text(
                        text = endingType.epilogue,
                        style = MaterialTheme.typography.bodyLarge,
                        color = ParchmentBone
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatPill("TIME", "${playTimeSeconds / 60}m ${playTimeSeconds % 60}s")
                        StatPill("CLUES", "$notesCollected / 9")
                        StatPill("CAUGHT", "$deathsCount")
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onReturnToMenu,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TarnishedBrass,
                    contentColor = ObsidianVoid
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.widthIn(max = 320.dp).fillMaxWidth().height(52.dp)
            ) {
                Text("RETURN TO MAIN MENU", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = AshGray)
        Text(value, style = MaterialTheme.typography.titleMedium, color = SpectralCyan)
    }
}
