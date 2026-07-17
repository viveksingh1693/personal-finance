package com.example.widget

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.glance.Button
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.MainActivity
import com.example.data.AppDatabase
import kotlinx.coroutines.flow.first
import java.util.Calendar

class FinanceGlanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val database = AppDatabase.getDatabase(context)
        val dao = database.financeDao()
        
        // Fetch current month's expenses
        val transactions = dao.getAllTransactions().first()
        val now = Calendar.getInstance()
        val currentMonthExpenses = transactions.filter { tx ->
            val cal = Calendar.getInstance().apply { timeInMillis = tx.date }
            tx.type == "EXPENSE" &&
                    cal.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
                    cal.get(Calendar.MONTH) == now.get(Calendar.MONTH)
        }.sumOf { it.amount }

        provideContent {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(Color(0xFF13171F)))
                    .padding(12.dp)
            ) {
                Column(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Finance OS",
                        style = TextStyle(
                            color = ColorProvider(Color(0xFF9CA3AF)), // TextSecondary
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    
                    Text(
                        text = "₹${currentMonthExpenses.toInt()}",
                        style = TextStyle(
                            color = ColorProvider(Color(0xFF10B981)), // EmeraldPrimary
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    
                    Text(
                        text = "Spent this month",
                        style = TextStyle(
                            color = ColorProvider(Color(0xFF6B7280)), // TextMuted
                            fontSize = 11.sp
                        )
                    )
                    
                    Spacer(modifier = GlanceModifier.height(8.dp))
                    
                    val quickAddIntent = Intent(context, MainActivity::class.java).apply {
                        putExtra("quick_add", true)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    }
                    
                    Button(
                        text = "+ Quick Add",
                        onClick = actionStartActivity(quickAddIntent),
                        modifier = GlanceModifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
