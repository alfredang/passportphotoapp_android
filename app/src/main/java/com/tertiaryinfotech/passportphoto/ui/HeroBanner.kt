package com.tertiaryinfotech.passportphoto.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Home-screen hero: a pair of mock passport photos and the app's tagline. */
@Composable
fun HeroBanner() {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(Brand.CardShape)
            .background(Brush.linearGradient(listOf(Color(0xFF006BF2), Color(0xFF5C45ED))))
            .semantics(mergeDescendants = true) {
                contentDescription = "Passport photos, right the first time. Checked against official rules. " +
                    "Printed on 4 by 6. All on your phone."
            },
    ) {
        // Soft decorative circle in the corner.
        Canvas(Modifier.size(160.dp).align(Alignment.TopEnd).offset(x = 60.dp, y = (-70).dp)) {
            drawCircle(Color.White.copy(alpha = 0.08f))
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(width = 120.dp, height = 130.dp).clearAndSetSemantics {}) {
                MockPassportPhoto(
                    width = 68.dp, height = 88.dp,
                    modifier = Modifier.align(Alignment.Center).offset(x = (-16).dp, y = 6.dp).rotate(-9f),
                )
                MockPassportPhoto(
                    width = 76.dp, height = 98.dp,
                    modifier = Modifier.align(Alignment.Center).offset(x = 12.dp).rotate(5f),
                )
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF34C759),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-2).dp, y = 2.dp)
                        .size(30.dp)
                        .background(Color.White, CircleShape),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Passport photos,\nright the first time.",
                    color = Color.White,
                    fontSize = 22.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    "Checked against official rules. Printed on 4×6. All on your phone.",
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                )
            }
        }
    }
}

/** A stylised passport photo: plain white background, head and shoulders, a white border. */
@Composable
private fun MockPassportPhoto(width: Dp, height: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(width, height)
            .shadow(6.dp, RoundedCornerShape(6.dp))
            .background(Color.White, RoundedCornerShape(6.dp))
            .padding(4.dp),
    ) {
        Canvas(Modifier.fillMaxWidth().size(width - 8.dp, height - 8.dp).clip(RoundedCornerShape(3.dp))) {
            val w = size.width
            val h = size.height
            drawRect(Color.White)
            // Shoulders
            drawOval(
                Color(0xFF29385C),
                topLeft = Offset(w * 0.04f, h * 0.77f),
                size = Size(w * 0.92f, h * 0.5f),
            )
            // Neck
            drawRect(
                Color(0xFFE3B899),
                topLeft = Offset(w * 0.4f, h * 0.64f),
                size = Size(w * 0.2f, h * 0.15f),
            )
            // Head
            drawOval(
                Color(0xFFF2C7A6),
                topLeft = Offset(w * 0.27f, h * 0.25f),
                size = Size(w * 0.46f, h * 0.44f),
            )
            // Hair (top half of an oval)
            drawArc(
                Color(0xFF33241A),
                startAngle = 180f, sweepAngle = 180f, useCenter = true,
                topLeft = Offset(w * 0.25f, h * 0.2f),
                size = Size(w * 0.5f, h * 0.4f),
            )
            // Eyes
            val eyeR = w * 0.025f
            drawCircle(Color(0xFF33241A), eyeR, Offset(w * 0.42f, h * 0.47f))
            drawCircle(Color(0xFF33241A), eyeR, Offset(w * 0.58f, h * 0.47f))
            drawRoundRect(
                Color.Black.copy(alpha = 0.08f),
                size = Size(w, h),
                cornerRadius = CornerRadius(3f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(1f),
            )
        }
    }
}
