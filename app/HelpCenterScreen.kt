package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.FaqItem
import com.example.model.LoopSocialCatalog
import com.example.model.SupportTicket
import com.example.model.UiState
import com.example.ui.theme.LoopEmerald
import com.example.ui.theme.LoopGold
import com.example.ui.theme.LoopNavy
import com.example.ui.theme.LoopNavyElevated
import com.example.ui.theme.LoopNavySurface
import com.example.ui.theme.LoopOrange
import com.example.ui.theme.LoopWhite

@Composable
fun HelpCenterScreen(
  faqsState: UiState<List<FaqItem>>,
  ticketsState: UiState<List<SupportTicket>>,
  isBusy: Boolean,
  onSubmitTicket: (category: String, subject: String, description: String, onDone: () -> Unit) -> Unit,
  onClose: () -> Unit,
) {
  BackHandler(onBack = onClose)

  var faqSearch by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf(LoopSocialCatalog.ticketCategories.first()) }
  var subject by remember { mutableStateOf("") }
  var description by remember { mutableStateOf("") }

  val faqs = (faqsState as? UiState.Success)?.data.orEmpty()
  val tickets = (ticketsState as? UiState.Success)?.data.orEmpty()
  val filteredFaqs = remember(faqs, faqSearch) {
    val q = faqSearch.trim().lowercase()
    if (q.isEmpty()) faqs
    else faqs.filter {
      it.question.lowercase().contains(q) || it.answer.lowercase().contains(q) || it.category.lowercase().contains(q)
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(LoopNavy)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
      IconButton(onClick = onClose) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = LoopWhite)
      }
      Text("Help Center & Support", style = MaterialTheme.typography.titleLarge, color = LoopWhite)
    }

    LazyColumn(
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.fillMaxSize(),
    ) {
      item {
        OutlinedTextField(
          value = faqSearch,
          onValueChange = { faqSearch = it },
          placeholder = { Text("Search FAQs (rewards, recharge, monetization)...") },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }

      item {
        Text("Frequently Asked Questions", style = MaterialTheme.typography.titleLarge, color = LoopWhite)
      }

      items(filteredFaqs, key = { it.id }) { faq ->
        Card(
          colors = CardDefaults.cardColors(containerColor = LoopNavySurface),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Text(faq.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = LoopOrange)
            Spacer(Modifier.height(4.dp))
            Text(faq.question, style = MaterialTheme.typography.titleMedium, color = LoopWhite)
            Spacer(Modifier.height(4.dp))
            Text(faq.answer, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }

      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = LoopNavySurface),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = LoopOrange)
              Spacer(Modifier.width(8.dp))
              Text("Contact Support / Submit Ticket", style = MaterialTheme.typography.titleLarge, color = LoopWhite)
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(LoopSocialCatalog.ticketCategories) { cat ->
                val active = selectedCategory == cat
                Surface(
                  color = if (active) LoopOrange else LoopNavyElevated,
                  shape = RoundedCornerShape(50),
                  modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { selectedCategory = cat },
                ) {
                  Text(cat, style = MaterialTheme.typography.labelSmall, color = LoopWhite, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                }
              }
            }
            OutlinedTextField(
              value = subject,
              onValueChange = { if (it.length <= 120) subject = it },
              label = { Text("Subject") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("support_subject_input"),
            )
            OutlinedTextField(
              value = description,
              onValueChange = { if (it.length <= 1000) description = it },
              label = { Text("Describe your issue") },
              minLines = 3,
              modifier = Modifier.fillMaxWidth().testTag("support_desc_input"),
            )
            Button(
              onClick = {
                onSubmitTicket(selectedCategory, subject, description) {
                  subject = ""
                  description = ""
                }
              },
              enabled = !isBusy && subject.trim().length >= 4 && description.trim().length >= 10,
              colors = ButtonDefaults.buttonColors(containerColor = LoopOrange),
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("submit_ticket_button"),
            ) {
              Text("Submit Support Ticket")
            }
          }
        }
      }

      if (tickets.isNotEmpty()) {
        item {
          Text("My Support Tickets (${tickets.size})", style = MaterialTheme.typography.titleLarge, color = LoopWhite)
        }
        items(tickets, key = { it.id }) { ticket ->
          Card(
            colors = CardDefaults.cardColors(containerColor = LoopNavySurface),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(ticket.subject, style = MaterialTheme.typography.titleMedium, color = LoopWhite, modifier = Modifier.weight(1f))
                Text(
                  text = ticket.status.replace("_", " ").uppercase(),
                  style = MaterialTheme.typography.labelSmall,
                  color = if (ticket.status == "resolved") LoopEmerald else LoopGold,
                )
              }
              Text(ticket.category, style = MaterialTheme.typography.labelSmall, color = LoopOrange)
              Spacer(Modifier.height(4.dp))
              Text(ticket.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              if (!ticket.adminReply.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Surface(color = LoopNavyElevated, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                  Text(
                    text = "Support Reply: ${ticket.adminReply}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LoopEmerald,
                    modifier = Modifier.padding(10.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
