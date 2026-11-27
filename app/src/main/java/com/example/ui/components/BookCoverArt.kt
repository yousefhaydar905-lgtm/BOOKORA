package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.BookEntity
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CormorantGaramondFamily
import com.example.ui.theme.IvoryText
import java.io.File

@Composable
fun BookCoverArt(
    book: BookEntity,
    modifier: Modifier = Modifier,
    showTitleOverlay: Boolean = true
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .aspectRatio(0.68f)
            .shadow(10.dp, shape, ambientColor = Color.Black.copy(alpha = 0.5f))
            .clip(shape)
            .border(1.dp, AntiqueGold.copy(alpha = 0.35f), shape)
    ) {
        when {
            book.coverType == "FILE" && !book.coverPath.isNullOrBlank() -> {
                AsyncImage(
                    model = File(book.coverPath),
                    contentDescription = "${book.title} cover",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color(0xCC0A1128)),
                                startY = 180f
                            )
                        )
                )
            }
            book.coverType == "ASSET_SCIENCE" -> {
                Image(
                    painter = painterResource(id = R.drawable.img_cover_science),
                    contentDescription = "${book.title} cover",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                if (showTitleOverlay) {
                    EditorialCoverOverlay(book.title, book.author)
                }
            }
            book.coverType == "ASSET_LITERATURE" -> {
                Image(
                    painter = painterResource(id = R.drawable.img_cover_literature),
                    contentDescription = "${book.title} cover",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                if (showTitleOverlay) {
                    EditorialCoverOverlay(book.title, book.author)
                }
            }
            else -> {
                val gradient = when (book.coverType) {
                    "PRESET_ROYAL" -> listOf(Color(0xFF14285B), Color(0xFF0A1432))
                    "PRESET_EMERALD" -> listOf(Color(0xFF0E3336), Color(0xFF071B22))
                    "PRESET_BURGUNDY" -> listOf(Color(0xFF3E182E), Color(0xFF190A18))
                    else -> listOf(Color(0xFF16244D), Color(0xFF0A1128))
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(gradient))
                ) {
                    // Book spine highlight
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(8.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.14f),
                                        Color.Black.copy(alpha = 0.3f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    // Gold inner filigree frame
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp)
                            .border(
                                1.dp,
                                AntiqueGold.copy(alpha = 0.45f),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "BOOKORA",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 2.sp,
                                    color = AntiqueGold.copy(alpha = 0.85f)
                                )
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = book.title,
                                    fontFamily = CormorantGaramondFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    lineHeight = 18.sp,
                                    color = IvoryText,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .width(26.dp)
                                        .height(1.dp)
                                        .background(AntiqueGold)
                                )
                            }
                            Text(
                                text = book.author,
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialCoverOverlay(title: String, author: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color(0x99081026), Color(0xEE081026)),
                    startY = 120f
                )
            )
            .padding(10.dp),
        contentAlignment = Alignment.BottomStart
    ) {
        Column {
            Text(
                text = title,
                fontFamily = CormorantGaramondFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                lineHeight = 16.sp,
                color = IvoryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = author,
                style = MaterialTheme.typography.labelSmall,
                color = ChampagneGold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
