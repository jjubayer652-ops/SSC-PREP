package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.webkit.WebView
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.model.QuestionTable
import com.example.model.SubjectAnimationStyle
import com.example.ui.theme.OutlineDark

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun QuestionDiagramView(
    svgMarkup: String,
    animStyle: SubjectAnimationStyle,
    animateInPracticeMode: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val diagramDesc = stringResource(id = R.string.cd_diagram)
    var revealed by remember(svgMarkup, animateInPracticeMode) {
        mutableStateOf(!animateInPracticeMode)
    }

    LaunchedEffect(svgMarkup, animateInPracticeMode) {
        if (animateInPracticeMode) {
            revealed = false
            revealed = true
        }
    }

    val containerAlpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = if (animateInPracticeMode) 500 else 0, easing = FastOutSlowInEasing),
        label = "diagram_alpha",
    )

    val containerScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.86f,
        animationSpec = tween(durationMillis = if (animateInPracticeMode) 520 else 0, easing = FastOutSlowInEasing),
        label = "diagram_scale",
    )

    val cornerRadius by animateDpAsState(
        targetValue = if (revealed) 18.dp else 96.dp,
        animationSpec = tween(durationMillis = if (animateInPracticeMode) 620 else 0, easing = FastOutSlowInEasing),
        label = "diagram_corner",
    )

    val shape = RoundedCornerShape(cornerRadius)
    val htmlPayload = remember(svgMarkup, animStyle, animateInPracticeMode) {
        buildSvgHtml(svgMarkup, animStyle, animateInPracticeMode)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = if (animateInPracticeMode) Icons.Filled.Animation else Icons.Filled.Visibility,
                contentDescription = null,
                tint = if (animateInPracticeMode) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 2.dp),
            )
            Text(
                text = if (animateInPracticeMode) {
                    "Interactive Target Highlight (Practice Mode)"
                } else {
                    "Exam Diagram (Static Focus Mode)"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (animateInPracticeMode) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = diagramDesc }
                .graphicsLayer {
                    scaleX = containerScale
                    scaleY = containerScale
                }
                .alpha(containerAlpha)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                .border(
                    width = 1.dp,
                    color = if (animateInPracticeMode) accentColor.copy(alpha = 0.4f) else OutlineDark,
                    shape = shape,
                )
                .padding(8.dp),
        ) {
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp, max = 270.dp),
                factory = { ctx ->
                    WebView(ctx).apply {
                        setBackgroundColor(AndroidColor.TRANSPARENT)
                        settings.javaScriptEnabled = false
                        settings.loadsImagesAutomatically = false
                        settings.builtInZoomControls = false
                        isVerticalScrollBarEnabled = false
                        isHorizontalScrollBarEnabled = false
                    }
                },
                update = { webView ->
                    if (webView.tag != htmlPayload) {
                        webView.tag = htmlPayload
                        webView.loadDataWithBaseURL(null, htmlPayload, "text/html", "utf-8", null)
                    }
                },
            )
        }
    }
}

private fun adaptSvgForDarkGreenTheme(rawSvg: String): String {
    // Remap light-mode literal ink/surface hexes inside pre-extracted SVGs to dark-green palette
    // without touching any text labels, numbers, or mathematical content.
    return rawSvg
        .replace("#0F172A", "#F0F6FC", ignoreCase = true)
        .replace("#18181B", "#F0F6FC", ignoreCase = true)
        .replace("#1E293B", "#E2E8F0", ignoreCase = true)
        .replace("#475569", "#9EAAB8", ignoreCase = true)
        .replace("#52525B", "#9EAAB8", ignoreCase = true)
        .replace("#64748B", "#9EAAB8", ignoreCase = true)
        .replace("fill=\"#FFFFFF\"", "fill=\"#161B22\"", ignoreCase = true)
        .replace("fill=\"#F8FAFC\"", "fill=\"#1F2630\"", ignoreCase = true)
        .replace("fill=\"#F1F5F9\"", "fill=\"#1F2630\"", ignoreCase = true)
        .replace("stroke=\"#E2E8F0\"", "stroke=\"#2B333F\"", ignoreCase = true)
        .replace("stroke=\"#CBD5E1\"", "stroke=\"#334155\"", ignoreCase = true)
        .replace("#0F5E63", "#2DD4BF", ignoreCase = true)
        .replace("#0A474B", "#5EEAD4", ignoreCase = true)
        .replace("#4F46E5", "#2DD4BF", ignoreCase = true)
        .replace("#E0E7FF", "#123532", ignoreCase = true)
}

private fun buildSvgHtml(
    svgMarkup: String,
    animStyle: SubjectAnimationStyle,
    animateInPracticeMode: Boolean,
): String {
    val darkSvg = adaptSvgForDarkGreenTheme(svgMarkup)
    val hasExplicitGeneralMathClasses =
        darkSvg.contains("anim-blink") || darkSvg.contains("anim-trace") || darkSvg.contains("anim-pulse-dot")

    // Exact General Math interactive color-blink keyframes (disabled in Exam mode)
    val practiceCss = if (!animateInPracticeMode) {
        ".practice-only { display: none !important; }"
    } else {
        // Fallback smart target highlight for subjects whose SVGs lack explicit .anim-blink-* tags
        val genericTargetBlinkCss = if (hasExplicitGeneralMathClasses) {
            ""
        } else {
            val subjectSpecificFlow = when (animStyle) {
                SubjectAnimationStyle.PHYSICS -> """
                    svg path[stroke="#2DD4BF"], svg path[stroke="#EF4444"], svg path[stroke="#DC2626"],
                    svg path[stroke="#0284C7"], svg line[stroke="#2DD4BF"], svg line[stroke="#EF4444"],
                    svg polyline[stroke="#2DD4BF"], svg polyline[stroke="#EF4444"] {
                        stroke-dasharray: 8 4;
                        animation: diagBlinkStroke 1.5s ease-in-out infinite, phyDashFlow 2.6s linear infinite;
                    }
                    @keyframes phyDashFlow { to { stroke-dashoffset: -48; } }
                """.trimIndent()

                SubjectAnimationStyle.CHEMISTRY -> """
                    svg ellipse, svg circle[fill="none"][stroke="#2DD4BF"], svg circle[fill="none"][stroke="#EA580C"],
                    svg circle[fill="#2DD4BF"], svg circle[fill="#EF4444"], svg circle[fill="#F59E0B"] {
                        transform-box: fill-box;
                        transform-origin: center;
                        animation: diagBlinkStroke 1.6s ease-in-out infinite, diagPulseDot 1.8s ease-in-out infinite;
                    }
                """.trimIndent()

                SubjectAnimationStyle.BIOLOGY -> """
                    svg path[fill-opacity], svg ellipse[fill-opacity], svg polygon[fill-opacity],
                    svg circle[fill="#10B981"], svg circle[fill="#EF4444"], svg circle[fill="#F59E0B"] {
                        transform-box: fill-box;
                        transform-origin: center;
                        animation: diagBlinkAreaAlt 1.75s ease-in-out infinite;
                    }
                """.trimIndent()

                SubjectAnimationStyle.MATH, SubjectAnimationStyle.HUMANITIES -> """
                    svg path[fill-opacity], svg polygon[fill-opacity], svg rect[fill-opacity] {
                        animation: diagBlinkArea 1.65s ease-in-out infinite;
                    }
                """.trimIndent()
            }

            """
            /* Smart interactive color-blink for target highlights in non-GM diagrams */
            svg path[stroke="#EF4444"], svg line[stroke="#EF4444"], svg path[stroke="#DC2626"],
            svg line[stroke="#DC2626"], svg path[stroke="#F59E0B"], svg line[stroke="#F59E0B"],
            svg path[stroke="#2DD4BF"], svg line[stroke="#2DD4BF"], svg polygon[stroke="#EF4444"],
            svg polygon[stroke="#2DD4BF"] {
                animation: diagBlinkStroke 1.55s ease-in-out infinite;
            }
            svg circle[r="3"], svg circle[r="3.5"], svg circle[r="4"], svg circle[r="4.5"],
            svg circle[r="5"], svg circle[r="6"] {
                transform-box: fill-box;
                transform-origin: center;
                animation: diagPulseDot 1.45s ease-in-out infinite;
            }
            svg path[fill="#F59E0B"], svg polygon[fill="#F59E0B"], svg rect[fill="#F59E0B"],
            svg path[fill="#EF4444"], svg polygon[fill="#EF4444"] {
                animation: diagBlinkArea 1.65s ease-in-out infinite;
            }
            $subjectSpecificFlow
            """.trimIndent()
        }

        """
        .practice-only { display: inline; }
        .practice-mode .anim-blink-area { fill: #FBBF24; fill-opacity: 0.28; animation: diagBlinkArea 1.65s ease-in-out infinite; pointer-events: none; }
        .practice-mode .anim-blink-area-alt { fill: #34D399; fill-opacity: 0.24; animation: diagBlinkAreaAlt 1.65s ease-in-out infinite; pointer-events: none; }
        .practice-mode .anim-blink-stroke { animation: diagBlinkStroke 1.5s ease-in-out infinite; pointer-events: none; }
        .practice-mode .anim-blink-angle { fill: #F59E0B; fill-opacity: 0.26; stroke: #F59E0B; animation: diagBlinkAngle 1.55s ease-in-out infinite; pointer-events: none; }
        .practice-mode .anim-trace { stroke-dasharray: 320; stroke-dashoffset: 320; animation: diagTrace 2.2s cubic-bezier(.22,1,.36,1) infinite alternate; pointer-events: none; }
        .practice-mode .anim-pulse-dot { transform-box: fill-box; transform-origin: center; animation: diagPulseDot 1.45s ease-in-out infinite; }
        .practice-mode .anim-bar { transform-box: fill-box; transform-origin: bottom center; animation: diagBarGrow .85s cubic-bezier(.22,1,.36,1) both; }
        .practice-mode .anim-rot-1 { animation: diagRotGlow 2.4s ease-in-out infinite; }
        .practice-mode .anim-rot-2 { animation: diagRotGlow 2.4s ease-in-out .8s infinite; }

        @keyframes diagBlinkArea {
            0%, 100% { fill: #F59E0B; fill-opacity: 0.16; }
            50% { fill: #EF4444; fill-opacity: 0.48; }
        }
        @keyframes diagBlinkAreaAlt {
            0%, 100% { fill: var(--accent); fill-opacity: 0.15; }
            50% { fill: #10B981; fill-opacity: 0.40; }
        }
        @keyframes diagBlinkStroke {
            0%, 100% { stroke: var(--accent); stroke-opacity: 0.7; }
            50% { stroke: #EF4444; stroke-opacity: 1; stroke-width: 2.8; }
        }
        @keyframes diagBlinkAngle {
            0%, 100% { fill: #F59E0B; fill-opacity: 0.16; stroke: var(--accent); }
            50% { fill: #EF4444; fill-opacity: 0.44; stroke: #EF4444; }
        }
        @keyframes diagTrace {
            0%, 12% { stroke-dashoffset: 320; }
            78%, 100% { stroke-dashoffset: 0; }
        }
        @keyframes diagPulseDot {
            0%, 100% { transform: scale(1); opacity: 0.88; }
            50% { transform: scale(1.55); opacity: 1; }
        }
        @keyframes diagBarGrow {
            0% { transform: scaleY(0.2); opacity: 0.45; }
            100% { transform: scaleY(1); opacity: 1; }
        }
        @keyframes diagRotGlow {
            0%, 100% { opacity: 0.5; }
            50% { opacity: 1; }
        }
        $genericTargetBlinkCss
        """.trimIndent()
    }

    val wrapperClass = if (animateInPracticeMode) "dark practice-mode" else "dark"

    return """
        <!DOCTYPE html>
        <html class="dark">
        <head>
        <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0">
        <style>
          :root, .dark {
            --bg-canvas: #0D1117;
            --bg-surface: #161B22;
            --bg-subtle: #1F2630;
            --border-subtle: #2B333F;
            --text-primary: #F0F6FC;
            --text-secondary: #9EAAB8;
            --accent: #2DD4BF;
            --accent-soft: rgba(45, 212, 191, 0.16);
            --accent-ink: #5EEAD4;
          }
          html, body {
            margin: 0;
            padding: 0;
            background: transparent;
            color: var(--text-primary);
            display: flex;
            align-items: center;
            justify-content: center;
            overflow: hidden;
            font-family: sans-serif;
          }
          .diag-wrap {
            width: 100%;
            display: flex;
            align-items: center;
            justify-content: center;
          }
          svg {
            width: 100% !important;
            max-width: 100% !important;
            height: auto !important;
            max-height: 245px;
            display: block;
          }
          $practiceCss
        </style>
        </head>
        <body><div class="diag-wrap $wrapperClass">$darkSvg</div></body>
        </html>
    """.trimIndent()
}

@Composable
fun QuestionTableCard(
    table: QuestionTable,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, OutlineDark),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (table.headers.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(accentColor.copy(alpha = 0.16f))
                        .padding(vertical = 8.dp, horizontal = 6.dp),
                ) {
                    table.headers.forEach { header ->
                        Text(
                            text = header,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp),
                        )
                    }
                }
            }
            table.rows.forEachIndexed { idx, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (idx % 2 == 0) MaterialTheme.colorScheme.surface
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        )
                        .padding(vertical = 7.dp, horizontal = 6.dp),
                ) {
                    row.forEach { cell ->
                        Text(
                            text = cell,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp),
                        )
                    }
                }
            }
        }
    }
}
