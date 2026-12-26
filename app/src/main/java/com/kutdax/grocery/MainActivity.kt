package com.kutdax.grocery

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF101820)
private val Gold = Color(0xFFFFC857)
private val Cream = Color(0xFFFFFBF2)
private val Green = Color(0xFF1E7A55)

data class Product(val id: Int, val name: String, val category: String, val price: Int, val unit: String, val emoji: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { KutdaxApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KutdaxApp() {
    val products = remember { listOf(
        Product(1, "Fresh Potato", "Vegetables", 30, "1 kg", "🥔"),
        Product(2, "Red Tomato", "Vegetables", 40, "1 kg", "🍅"),
        Product(3, "Banana", "Fruits", 50, "1 dozen", "🍌"),
        Product(4, "Fresh Apple", "Fruits", 140, "1 kg", "🍎"),
        Product(5, "Milk", "Dairy", 30, "500 ml", "🥛"),
        Product(6, "Brown Bread", "Bakery", 45, "1 pack", "🍞"),
        Product(7, "Rice", "Staples", 65, "1 kg", "🍚"),
        Product(8, "Eggs", "Dairy", 72, "6 pcs", "🥚")
    ) }
    val context = LocalContext.current
    var category by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var screen by remember { mutableStateOf("Shop") }
    var cart by remember { mutableStateOf(loadCart(context)) }
    LaunchedEffect(cart) {
        context.getSharedPreferences("kutdax_local", android.content.Context.MODE_PRIVATE)
            .edit().putString("cart", cart.entries.joinToString(",") { "${it.key}:${it.value}" }).apply()
    }
    var orderPlaced by remember { mutableStateOf(context.getSharedPreferences("kutdax_local", android.content.Context.MODE_PRIVATE).getBoolean("order_placed", false)) }
    LaunchedEffect(orderPlaced) {
        context.getSharedPreferences("kutdax_local", android.content.Context.MODE_PRIVATE)
            .edit().putBoolean("order_placed", orderPlaced).apply()
    }
    var deliveryAddress by remember { mutableStateOf(context.getSharedPreferences("kutdax_local", android.content.Context.MODE_PRIVATE).getString("delivery_address", "") ?: "") }
    var role by remember { mutableStateOf("Customer") }
    val categories = listOf("All", "Vegetables", "Fruits", "Dairy", "Bakery", "Staples")
    val visible = products.filter {
        (category == "All" || it.category == category) &&
            (searchQuery.isBlank() || it.name.contains(searchQuery, ignoreCase = true))
    }
    val total = products.sumOf { p -> p.price * (cart[p.id] ?: 0) }
    fun changeQty(id: Int, delta: Int) {
        val next = ((cart[id] ?: 0) + delta).coerceAtLeast(0)
        cart = if (next == 0) cart - id else cart + (id to next)
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = Ink, secondary = Gold, background = Cream, surface = Color.White)) {
        Scaffold(
            containerColor = Cream,
            topBar = { TopAppBar(title = { Column {
                Text("KUTDAX", fontWeight = FontWeight.Black, letterSpacing = 2.sp, color = Gold)
                Text("Groceries, made simple", fontSize = 11.sp, color = Color.White.copy(alpha = .8f))
            } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Ink)) },
            bottomBar = { NavigationBar(containerColor = Ink) {
                listOf("Shop", "Cart", "Orders", "Dashboard").forEach { item ->
                    NavigationBarItem(selected = screen == item, onClick = { screen = item },
                        icon = { Text(when (item) { "Shop" -> "⌂"; "Cart" -> "🛒"; "Orders" -> "📦"; else -> "▦" }) },
                        label = { Text(item, color = Color.White, fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Gold, indicatorColor = Color(0xFF35414B), unselectedIconColor = Color.White))
                }
            } }
        ) { padding ->
            when (screen) {
                "Shop" -> ShopScreen(padding, categories, category, { category = it }, searchQuery, { searchQuery = it }, visible, cart, ::changeQty)
                "Cart" -> CartScreen(padding, products, cart, total, deliveryAddress, { deliveryAddress = it }, ::changeQty) {
                    context.getSharedPreferences("kutdax_local", android.content.Context.MODE_PRIVATE)
                        .edit().putString("delivery_address", deliveryAddress.trim()).apply()
                    orderPlaced = true; cart = emptyMap(); screen = "Orders"
                }
                "Orders" -> OrdersScreen(padding, orderPlaced, deliveryAddress)
                else -> DashboardScreen(padding, role, { role = it })
            }
        }
    }
}

@Composable
private fun ShopScreen(padding: PaddingValues, categories: List<String>, selected: String, onCategory: (String) -> Unit,
                       searchQuery: String, onSearch: (String) -> Unit, products: List<Product>, cart: Map<Int, Int>, onQty: (Int, Int) -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
        item {
            Spacer(Modifier.height(16.dp))
            Text("Good day 👋", color = Green, fontWeight = FontWeight.SemiBold)
            Text("What do you need today?", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.height(14.dp))
            Surface(color = Ink, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Text("FRESH PICKS", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("Daily essentials at your fingertips.", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text("Demo catalogue · Local shop ordering coming next", color = Color.White.copy(alpha = .7f), fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearch,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Search groceries") },
                placeholder = { Text("Search rice, milk, fruits...") }
            )
            Spacer(Modifier.height(12.dp))
            Text("Categories", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Ink)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                categories.take(3).forEach { c -> FilterChip(selected == c, { onCategory(c) }, label = { Text(c, fontSize = 11.sp) }) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                categories.drop(3).forEach { c -> FilterChip(selected == c, { onCategory(c) }, label = { Text(c, fontSize = 11.sp) }) }
            }
            Spacer(Modifier.height(10.dp))
        }
        if (products.isEmpty()) {
            item { Text("No matching products. Try another search.", color = Color.Gray, modifier = Modifier.padding(12.dp)) }
        }
        items(products) { p -> ProductRow(p, cart[p.id] ?: 0, onQty) }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun ProductRow(p: Product, qty: Int, onQty: (Int, Int) -> Unit) {
    Card(Modifier.fillMaxWidth().padding(vertical = 5.dp), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(color = Color(0xFFF4F0E8), shape = RoundedCornerShape(13.dp), modifier = Modifier.size(58.dp)) {
                Box(contentAlignment = Alignment.Center) { Text(p.emoji, fontSize = 28.sp) }
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(p.name, fontWeight = FontWeight.Bold, color = Ink)
                Text(p.unit, fontSize = 12.sp, color = Color.Gray)
                Text("₹${p.price}", color = Green, fontWeight = FontWeight.Bold)
            }
            if (qty == 0) Button(onClick = { onQty(p.id, 1) }, colors = ButtonDefaults.buttonColors(containerColor = Ink), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)) {
                Text("ADD", color = Gold)
            } else Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onQty(p.id, -1) }) { Icon(Icons.Default.Remove, "Remove") }
                Text("$qty", fontWeight = FontWeight.Bold)
                IconButton(onClick = { onQty(p.id, 1) }) { Icon(Icons.Default.Add, "Add") }
            }
        }
    }
}

@Composable
private fun CartScreen(padding: PaddingValues, products: List<Product>, cart: Map<Int, Int>, total: Int,
                       deliveryAddress: String, onAddressChange: (String) -> Unit,
                       onQty: (Int, Int) -> Unit, onCheckout: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(padding).padding(18.dp)) {
        Text("Your Cart", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(12.dp))
        val lines = products.filter { (cart[it.id] ?: 0) > 0 }
        if (lines.isEmpty()) Text("Your cart is empty. Add products from Shop.")
        lines.forEach { p ->
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(p.emoji, fontSize = 25.sp)
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(p.name, fontWeight = FontWeight.SemiBold)
                    Text("₹${p.price} × ${cart[p.id]}", color = Color.Gray)
                }
                IconButton(onClick = { onQty(p.id, -1) }) { Icon(Icons.Default.Remove, "Remove") }
                IconButton(onClick = { onQty(p.id, 1) }) { Icon(Icons.Default.Add, "Add") }
            }
            HorizontalDivider()
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = deliveryAddress,
            onValueChange = onAddressChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Delivery address") },
            placeholder = { Text("House, street, area, town, PIN code") },
            minLines = 2
        )
        Spacer(Modifier.height(8.dp))
        Text("Total: ₹$total", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
        Text("Demo checkout only — no payment or real order is sent.", fontSize = 11.sp, color = Color.Gray)
        Spacer(Modifier.height(8.dp))
        Button(onClick = onCheckout, enabled = lines.isNotEmpty() && deliveryAddress.isNotBlank(), modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Ink)) {
            Text("Place demo order", color = Gold)
        }
    }
}

@Composable
private fun OrdersScreen(padding: PaddingValues, placed: Boolean, deliveryAddress: String) {
    Column(Modifier.fillMaxSize().padding(padding).padding(18.dp)) {
        Text("My Orders", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(12.dp))
        if (placed) Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(16.dp)) {
                Text("Demo order created", fontWeight = FontWeight.Bold, color = Green)
                Text("Status: Awaiting shop confirmation")
                Text("Delivery address: $deliveryAddress")
                Text("Demo order status is saved on this device only.")
            }
        } else Text("No orders yet. Your demo orders will appear here.")
    }
}

@Composable
private fun DashboardScreen(padding: PaddingValues, role: String, onRole: (String) -> Unit) {
    Column(Modifier.fillMaxSize().padding(padding).padding(18.dp)) {
        Text("Dashboard", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Ink)
        Text("Preview workspace", color = Color.Gray)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Customer", "Shopkeeper", "Admin").forEach { FilterChip(selected = role == it, onClick = { onRole(it) }, label = { Text(it) }) }
        }
        Spacer(Modifier.height(12.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(16.dp)) {
                Text("$role mode", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(when (role) {
                    "Shopkeeper" -> "Shop products and incoming orders will be managed here after backend setup."
                    "Admin" -> "Admin controls, user approvals and shop management will be connected in a later backend phase."
                    else -> "Browse products, manage your cart and preview orders."
                })
                Spacer(Modifier.height(8.dp))
                Text("Backend, login and live order sync are not connected yet.", color = Color.Gray, fontSize = 12.sp)
            }
        }
    }
}

private fun loadCart(context: android.content.Context): Map<Int, Int> {
    val raw = context.getSharedPreferences("kutdax_local", android.content.Context.MODE_PRIVATE)
        .getString("cart", "") ?: ""
    if (raw.isBlank()) return emptyMap()
    return raw.split(",").mapNotNull { item ->
        val parts = item.split(":")
        if (parts.size != 2) null else {
            val id = parts[0].toIntOrNull()
            val qty = parts[1].toIntOrNull()
            if (id == null || qty == null || qty <= 0) null else id to qty
        }
    }.toMap()
}
