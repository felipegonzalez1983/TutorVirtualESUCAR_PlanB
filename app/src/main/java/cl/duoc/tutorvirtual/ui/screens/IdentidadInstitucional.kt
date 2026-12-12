
package cl.duoc.tutorvirtual.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import cl.duoc.tutorvirtual.R

// ======================================================
// TUTOR VIRTUAL ESUCAR
// IDENTIDAD VISUAL DE LA PANTALLA INICIO
//
// Logo ESUCAR: encabezado verde
// Logo Gobierno de Chile: pie de pagina
//
// Requiere:
// res/drawable/logo_esucar.png
// res/drawable/logo_gobierno_chile.png
// ======================================================

@Composable
fun EncabezadoInstitucionalEsucar(
    modifier: Modifier = Modifier
) {

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF174B35)
    ) {

        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    text = "TUTOR VIRTUAL ESUCAR",
                    color = Color(0xFFF4D77A),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                Image(
                    painter = painterResource(
                        id = R.drawable.logo_esucar
                    ),
                    contentDescription = "Emblema ESUCAR",
                    modifier = Modifier.size(84.dp),
                    contentScale = ContentScale.Fit
                )
            }

            Text(
                text = "Mi Agenda Académica",
                color = Color.White,
                fontSize = 27.sp,
                lineHeight = 33.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Organiza tu Trabajo de Título, " +
                        "consulta orientaciones y revisa " +
                        "tus actividades.",
                color = Color.White,
                fontSize = 14.sp,
                lineHeight = 21.sp
            )

            HorizontalDivider(
                color = Color.White.copy(alpha = 0.25f)
            )

            Text(
                text = "Tu espacio de apoyo académico",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

// ======================================================
// PIE DE PAGINA INSTITUCIONAL
// ======================================================

@Composable
fun PieInstitucionalEsucar(
    modifier: Modifier = Modifier
) {

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFFF5F7F3))
            .padding(16.dp),

        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        HorizontalDivider(
            color = Color(0xFFD6DDD6)
        )

        Text(
            text = "Tutor Virtual ESUCAR es un " +
                    "prototipo académico desarrollado " +
                    "con fines educativos. No constituye " +
                    "una aplicación oficial de " +
                    "Carabineros de Chile ni del " +
                    "Gobierno de Chile.",
            color = Color(0xFF365347),
            fontSize = 11.sp,
            lineHeight = 17.sp
        )

        Image(
            painter = painterResource(
                id = R.drawable.logo_gobierno_chile
            ),
            contentDescription = "Logo Gobierno de Chile",
            modifier = Modifier
                .align(Alignment.End)
                .width(150.dp)
                .height(62.dp),
            contentScale = ContentScale.Fit
        )
    }
}
