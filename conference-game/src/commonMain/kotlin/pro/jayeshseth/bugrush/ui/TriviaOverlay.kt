package pro.jayeshseth.bugrush.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pro.jayeshseth.bugrush.trivia.PowerUpType
import pro.jayeshseth.bugrush.trivia.QuestionTier
import pro.jayeshseth.bugrush.trivia.TriviaQuestion
import pro.jayeshseth.bugrush.trivia.VersionPerk

@Composable
fun TriviaOverlay(
    question: TriviaQuestion,
    perkOptions: List<VersionPerk>? = null,
    lockoutRemainingMs: Int = 0,
    selectedAnswerIndex: Int? = null,
    revealedAnswerIndex: Int? = null,
    onAnswerSelected: (Int) -> Unit,
    onPerkSelected: (VersionPerk) -> Unit = {}
) {
    val tierColor = when (question.tier) {
        QuestionTier.TIER_1_EASY -> Color(0xFF00E676)
        QuestionTier.TIER_2_MEDIUM -> Color(0xFF2979FF)
        QuestionTier.TIER_3_HARD -> Color(0xFFFFD600)
    }

    val optionKeys = listOf("1 / A", "2 / B", "3 / X", "4 / Y")
    val perkOptionKeys = listOf("1 / A", "2 / B", "3 / X")
    val isLocked = lockoutRemainingMs > 0
    val isRevealed = revealedAnswerIndex != null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66000000)),
        contentAlignment = Alignment.Center
    ) {
        if (perkOptions != null && perkOptions.isNotEmpty()) {
            // Roguelite Perk Upgrade Selection Modal
            Column(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth(0.92f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xCC101826))
                    .border(2.dp, Color(0xFF00E5FF), RoundedCornerShape(22.dp))
                    .padding(30.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x3300E5FF))
                        .border(1.dp, Color(0xFF00E5FF), RoundedCornerShape(8.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "🚀 COMPILE VERSION UPGRADE • CHOOSE 1 PERK",
                        color = Color(0xFF00E5FF),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = ArcadeTheme.pixelHeader
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "CORRECT ANSWER! INSTALL ROGUELITE MODULE:",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = ArcadeTheme.pixelHeader,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    perkOptions.forEachIndexed { index, perk ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF1B2738))
                                .border(1.5.dp, Color(0xFF00E5FF), RoundedCornerShape(14.dp))
                                .clickable { onPerkSelected(perk) }
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF00E5FF))
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = perkOptionKeys.getOrElse(index) { "${index + 1}" },
                                    color = Color(0xFF0A0E14),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = ArcadeTheme.pixelHeader
                                )
                            }

                            Spacer(modifier = Modifier.width(18.dp))

                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = perk.title,
                                        color = Color.White,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = ArcadeTheme.pixelHeader
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = perk.badge,
                                        color = Color(0xFF00E676),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = ArcadeTheme.pixelHeader
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = perk.subtitle,
                                    color = Color(0xFFCFD8DC),
                                    fontSize = 16.sp,
                                    lineHeight = 22.sp,
                                    fontFamily = ArcadeTheme.terminalBody
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "SELECT WITH MOUSE, KEYBOARD [1, 2, 3], OR CONTROLLER [A, B, X]",
                    color = Color(0xFF90A4AE),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = ArcadeTheme.terminalBody
                )
            }
        } else {
            // Trivia Question Modal
            Column(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth(0.92f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xCC101826))
                    .border(2.dp, tierColor, RoundedCornerShape(22.dp))
                    .padding(30.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Tier Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(tierColor.copy(alpha = 0.2f))
                        .border(1.dp, tierColor, RoundedCornerShape(8.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "${question.tier.displayName.uppercase()} • REWARD: ${question.powerUp.title.uppercase()} + PERK UPGRADE",
                        color = tierColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = ArcadeTheme.pixelHeader
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // High-Tension Danger Alert Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x33FF1744))
                        .border(1.dp, Color(0xFFFF1744), RoundedCornerShape(8.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "⚠️ WARNING: VULNERABLE STATE • 2X DAMAGE • POINT COLLECTION SUSPENDED!",
                        color = Color(0xFFFF5252),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = ArcadeTheme.pixelHeader
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Decryption Lockout Progress Bar
                if (isLocked) {
                    val sec = lockoutRemainingMs / 1000
                    val tenths = (lockoutRemainingMs % 1000) / 100
                    val progress = (2000 - lockoutRemainingMs).coerceIn(0, 2000) / 2000f
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "DECRYPTING SYSTEM... ${sec}.${tenths}s",
                            color = Color(0xFF00E5FF),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = ArcadeTheme.pixelHeader
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF0F1722))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction = progress)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF00E5FF))
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Question Text
                Text(
                    text = question.question,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = ArcadeTheme.terminalBody,
                    textAlign = TextAlign.Center,
                    lineHeight = 34.sp
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Options List
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    question.options.forEachIndexed { index, optionText ->
                        val isCorrect = isRevealed && index == revealedAnswerIndex
                        val isSelectedWrong = isRevealed && index == selectedAnswerIndex && index != revealedAnswerIndex
                        val isOtherRevealed = isRevealed && !isCorrect && !isSelectedWrong

                        val borderColor = when {
                            isCorrect -> Color(0xFF00E676)
                            isSelectedWrong -> Color(0xFFFF1744)
                            isOtherRevealed -> Color(0xFF334764).copy(alpha = 0.3f)
                            isLocked -> Color(0xFF334764).copy(alpha = 0.4f)
                            else -> tierColor.copy(alpha = 0.6f)
                        }

                        val borderWidth = if (isCorrect || isSelectedWrong) 2.dp else 1.2.dp

                        val backgroundColor = when {
                            isCorrect -> Color(0x3300E676)
                            isSelectedWrong -> Color(0x33FF1744)
                            isOtherRevealed -> Color(0xFF1B2738).copy(alpha = 0.4f)
                            isLocked -> Color(0xFF1B2738).copy(alpha = 0.35f)
                            else -> Color(0xFF1B2738)
                        }

                        val textColor = when {
                            isCorrect -> Color(0xFF00E676)
                            isSelectedWrong -> Color(0xFFFF5252)
                            isOtherRevealed -> Color(0xFFECEFF1).copy(alpha = 0.4f)
                            isLocked -> Color(0xFFECEFF1).copy(alpha = 0.4f)
                            else -> Color.White
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(backgroundColor)
                                .border(borderWidth, borderColor, RoundedCornerShape(14.dp))
                                .clickable(enabled = !isLocked && !isRevealed) { onAnswerSelected(index) }
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when {
                                            isCorrect -> Color(0xFF00E676)
                                            isSelectedWrong -> Color(0xFFFF1744)
                                            else -> Color(0xFF0F1722).copy(alpha = if (isLocked || isOtherRevealed) 0.4f else 1.0f)
                                        }
                                    )
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = optionKeys.getOrElse(index) { "$index" },
                                    color = when {
                                        isCorrect || isSelectedWrong -> Color(0xFF0A0E14)
                                        isLocked || isOtherRevealed -> tierColor.copy(alpha = 0.4f)
                                        else -> tierColor
                                    },
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = ArcadeTheme.pixelHeader
                                )
                            }

                            Spacer(modifier = Modifier.width(18.dp))

                            Text(
                                text = optionText,
                                color = textColor,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = ArcadeTheme.terminalBody,
                                modifier = Modifier.weight(1f)
                            )

                            if (isCorrect) {
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "[✓ CORRECT]",
                                    color = Color(0xFF00E676),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = ArcadeTheme.pixelHeader
                                )
                            } else if (isSelectedWrong) {
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "[✗ WRONG]",
                                    color = Color(0xFFFF1744),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = ArcadeTheme.pixelHeader
                                )
                            }
                        }
                    }
                }

                // Technical Explanation Callout
                if (isRevealed && question.explanation.isNotBlank()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xEE101E2E))
                            .border(1.5.dp, Color(0xFF00E5FF), RoundedCornerShape(12.dp))
                            .padding(horizontal = 18.dp, vertical = 14.dp)
                    ) {
                        Column {
                            Text(
                                text = "💡 TECHNICAL EXPLANATION",
                                color = Color(0xFF00E5FF),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = ArcadeTheme.pixelHeader
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = question.explanation,
                                color = Color(0xFFECEFF1),
                                fontSize = 16.sp,
                                lineHeight = 22.sp,
                                fontFamily = ArcadeTheme.terminalBody
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = when {
                        isRevealed -> "DECRYPTING ANSWER & EXPLANATION... AUTO-RESUMING"
                        isLocked -> "DECRYPTION LOCKOUT IN PROGRESS • AVOID ATTACKING BUGS"
                        else -> "SELECT WITH MOUSE, KEYBOARD [1-4 OR A-D], OR CONTROLLER [A, B, X, Y]"
                    },
                    color = when {
                        isRevealed -> Color(0xFF00E5FF)
                        isLocked -> Color(0xFFFF5252)
                        else -> Color(0xFF90A4AE)
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = ArcadeTheme.terminalBody
                )
            }
        }
    }
}

@Preview
@Composable
fun TriviaQuestionModalPreview() {
    TriviaOverlay(
        question = TriviaQuestion(
            id = "q_preview_1",
            tier = QuestionTier.TIER_2_MEDIUM,
            powerUp = PowerUpType.SPEED_MAGNET,
            question = "What does the 'crossinline' modifier do on a higher-order lambda parameter?",
            options = listOf(
                "Prevents non-local returns from the passed lambda",
                "Forces execution on a separate coroutine thread",
                "Caches the compiled bytecode across multiple calls",
                "Converts the lambda into a Java Functional Interface"
            ),
            correctIndex = 0,
            explanation = "crossinline preserves inlining benefits while disallowing non-local returns."
        ),
        perkOptions = null,
        onAnswerSelected = {},
        onPerkSelected = {}
    )
}

@Preview
@Composable
fun TriviaPerkSelectionModalPreview() {
    TriviaOverlay(
        question = TriviaQuestion(
            id = "q_preview_2",
            tier = QuestionTier.TIER_3_HARD,
            powerUp = PowerUpType.OVERCHARGE_INVINCIBLE,
            question = "Dummy question",
            options = listOf("A", "B", "C", "D"),
            correctIndex = 0,
            explanation = ""
        ),
        perkOptions = listOf(
            VersionPerk.GARBAGE_COLLECTOR_DRONE,
            VersionPerk.COROUTINES_TURRET,
            VersionPerk.JIT_COMPILER
        ),
        onAnswerSelected = {},
        onPerkSelected = {}
    )
}
