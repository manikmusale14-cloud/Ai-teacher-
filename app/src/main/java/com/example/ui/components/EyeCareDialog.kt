package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun EyeCareBreakDialog(
    isDailyLimit: Boolean,
    studentNameMr: String,
    onContinue: () -> Unit,
    onResetTimer: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onContinue,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (isDailyLimit) "🌙" else "👀",
                    fontSize = 36.sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (isDailyLimit) {
                        "शाब्बास $studentNameMr! आजचा अभ्यास पूर्ण झाला."
                    } else {
                        "डोळ्यांची काळजी — ५ मिनिटे विश्रांती!"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        text = {
            Text(
                text = if (isDailyLimit) {
                    "आजचा तुमचा अभ्यासाचा वेळ पूर्ण झाला आहे. थोडं पाणी प्या, खेळा आणि उद्या पुन्हा भेटूया!"
                } else {
                    "तुम्ही २० मिनिटे छान अभ्यास केला! आता थोडं दूर पहा, डोळे मिटून उघडा आणि थोडं पाणी प्या."
                },
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        },
        confirmButton = {
            Button(
                onClick = onResetTimer,
                modifier = Modifier.testTag("eyecare_reset_button")
            ) {
                Text(if (isDailyLimit) "उद्या भेटूया (Reset)" else "विश्रांती घेतली!")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onContinue,
                modifier = Modifier.testTag("eyecare_continue_button")
            ) {
                Text("थोडं अजून शिकते")
            }
        }
    )
}
