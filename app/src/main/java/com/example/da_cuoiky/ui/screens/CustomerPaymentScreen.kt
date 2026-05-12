package com.example.da_cuoiky.ui.screens

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.da_cuoiky.model.*
import kotlinx.coroutines.launch

// Payment Constants
object PaymentConstants {
    const val BANK_CODE = "mbbank"
    const val ACCOUNT_NUMBER = "0777584808"
    const val ACCOUNT_NAME = "PHAM KHA MINH NGUYEN"
}

enum class CustomerPaymentMethod { COD, QR }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerPaymentScreen(
    totalAmount: Int,
    deliveryInfo: DeliveryInfo,
    cartItems: List<OrderItem>,
    onPaymentComplete: (String) -> Unit,
    onBack: () -> Unit,
    navigateToTracking: (String) -> Unit
) {
    var selectedMethod by remember { mutableStateOf<CustomerPaymentMethod?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    var paymentSuccess by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var currentOrderId by remember { mutableStateOf<String?>(null) }
    var showQRModal by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Thanh Toán", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (paymentSuccess) {
                // Success Dialog
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        null,
                        modifier = Modifier.size(80.dp),
                        tint = Color(0xFF4CAF50)
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        "Thanh Toán Thành Công!",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Mã đơn: ${currentOrderId}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.height(32.dp))
                    Button(
                        onClick = { onPaymentComplete(currentOrderId ?: "") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Xem Đơn Hàng", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Order Summary
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Tóm Tắt Đơn Hàng", fontWeight = FontWeight.Bold)
                            HorizontalDivider()
                            InfoRow("Mã đơn", "Đang tạo...")
                            InfoRow("Tổng tiền", "%,d ₫".format(totalAmount))
                            InfoRow("Người nhận", deliveryInfo.fullName)
                            InfoRow("SĐT", deliveryInfo.phone)
                            InfoRow("Địa chỉ", deliveryInfo.address)
                        }
                    }

                    // Payment Method Selection
                    Text("Chọn Phương Thức Thanh Toán", fontWeight = FontWeight.Bold)
                    
                    PaymentMethodCard(
                        title = "Thanh Toán Khi Nhận Hàng (COD)",
                        description = "Thanh toán tiền mặt khi nhận đơn hàng",
                        icon = Icons.Default.CheckCircle,
                        isSelected = selectedMethod == CustomerPaymentMethod.COD,
                        onClick = { selectedMethod = CustomerPaymentMethod.COD }
                    )
                    
                    PaymentMethodCard(
                        title = "Chuyển Khoản QR",
                        description = "Quét mã QR để thanh toán ngay",
                        icon = Icons.Default.QrCodeScanner,
                        isSelected = selectedMethod == CustomerPaymentMethod.QR,
                        onClick = { selectedMethod = CustomerPaymentMethod.QR }
                    )


                    errorMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }

                // Confirm Button
                Button(
                    onClick = {
                        selectedMethod?.let { method ->
                            when (method) {
                                CustomerPaymentMethod.COD -> {
                                    isProcessing = true
                                    scope.launch {
                                        try {
                                            val apiService = com.example.da_cuoiky.network.RetrofitClient.instance
                                            val request = mutableMapOf<String, String>(
                                                "phuong_thuc_thanh_toan" to "tien_mat",
                                                "ho_ten" to deliveryInfo.fullName,
                                                "so_dien_thoai" to deliveryInfo.phone,
                                                "dia_chi" to deliveryInfo.address,
                                                "ghi_chu" to deliveryInfo.note,
                                                "tong_tien" to totalAmount.toString()
                                            )
                                            val itemsJson = cartItems.map {
                                                """{"ma_mon_an":"${it.menuItemId}","so_luong":${it.qty},"don_gia":${it.price}}"""
                                            }.joinToString(",")
                                            request["items"] = "[$itemsJson]"

                                            Log.d("PAYMENT_DEBUG", "COD Request: $request")

                                            val response = apiService.createCustomerOrder(request)

                                            if (response.isSuccessful && response.body()?.status == "success") {
                                                val responseBody = response.body()
                                                val serverOrderId = responseBody?.data?.get("id_hoa_don")?.toString()
                                                if (serverOrderId != null && serverOrderId.isNotEmpty()) {
                                                    paymentSuccess = true
                                                    currentOrderId = serverOrderId
                                                } else {
                                                    currentOrderId = "ORD" + System.currentTimeMillis()
                                                    paymentSuccess = true
                                                }
                                            } else {
                                                errorMessage = response.body()?.message ?: "Thanh toán thất bại"
                                            }
                                        } catch (e: Exception) {
                                            errorMessage = "Lỗi mạng: ${e.message}"
                                        } finally {
                                            isProcessing = false
                                        }
                                    }
                                }
                                CustomerPaymentMethod.QR -> {
                                    showQRModal = true
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(56.dp),
                    enabled = selectedMethod != null && !isProcessing,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    } else {
                        Text(
                            if (selectedMethod == CustomerPaymentMethod.QR) "Xác Nhận Chuyển Khoản" else "Xác Nhận Đặt Hàng",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        }
    }

    // QR Payment ModalBottomSheet
    if (showQRModal) {
        QRPaymentModalBottomSheet(
            totalAmount = totalAmount,
            deliveryInfo = deliveryInfo,
            cartItems = cartItems,
            onDismiss = { showQRModal = false },
            onConfirmPayment = { orderId ->
                showQRModal = false
                navigateToTracking(orderId)
            }
        )
    }
}

@Composable
private fun PaymentMethodCard(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(
            2.dp,
            if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                        else MaterialTheme.colorScheme.surfaceVariant,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    null,
                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
            RadioButton(selected = isSelected, onClick = onClick)
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = MaterialTheme.colorScheme.outline)
        Text(value, fontWeight = FontWeight.Medium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QRPaymentModalBottomSheet(
    totalAmount: Int,
    deliveryInfo: DeliveryInfo,
    cartItems: List<OrderItem>,
    onDismiss: () -> Unit,
    onConfirmPayment: (String) -> Unit
) {
    var isProcessing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var orderId by remember { mutableStateOf<String?>(null) }
    val transferContent = remember { "DONHANG_${System.currentTimeMillis()}" }

    val scope = rememberCoroutineScope()

    // VietQR URL Construction
    val qrUrl = remember(totalAmount, transferContent) {
        "https://img.vietqr.io/image/${PaymentConstants.BANK_CODE}-${PaymentConstants.ACCOUNT_NUMBER}-compact2.png" +
                "?amount=$totalAmount" +
                "&addInfo=$transferContent" +
                "&accountName=${java.net.URLEncoder.encode(PaymentConstants.ACCOUNT_NAME, "UTF-8")}"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                "Thanh Toán QR",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // QR Code Display using Coil AsyncImage
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AsyncImage(
                        model = qrUrl,
                        contentDescription = "VietQR Code",
                        modifier = Modifier
                            .size(200.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, Color.LightGray, RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Fit
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))

                    // Bank Info Section
                    Text(
                        "NGÂN HÀNG QUÂN ĐỘI (MB)",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF1A237E)
                    )
                    Text(
                        "STK: ${PaymentConstants.ACCOUNT_NUMBER}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "CHỦ TK: ${PaymentConstants.ACCOUNT_NAME}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), thickness = 0.5.dp)
                    
                    Text(
                        "Số tiền:",
                        color = MaterialTheme.colorScheme.outline,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "%,d ₫".format(totalAmount),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Text(
                        "Nội dung:",
                        color = MaterialTheme.colorScheme.outline,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        transferContent,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        "Mã đơn: ${orderId ?: "Chờ khởi tạo"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            errorMessage?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            
            // Confirm Payment Button
            Button(
                onClick = {
                    isProcessing = true
                    scope.launch {
                        try {
                            val apiService = com.example.da_cuoiky.network.RetrofitClient.instance
                            val request = mutableMapOf<String, String>(
                                "phuong_thuc_thanh_toan" to "qr",
                                "ho_ten" to deliveryInfo.fullName,
                                "so_dien_thoai" to deliveryInfo.phone,
                                "dia_chi" to deliveryInfo.address,
                                "ghi_chu" to deliveryInfo.note,
                                "tong_tien" to totalAmount.toString(),
                                "noi_dung_chuyen_khoan" to transferContent
                            )
                            val itemsJson = cartItems.map {
                                """{"ma_mon_an":"${it.menuItemId}","so_luong":${it.qty},"don_gia":${it.price}}"""
                            }.joinToString(",")
                            request["items"] = "[$itemsJson]"

                            Log.d("PAYMENT_DEBUG", "QR Request: $request")

                            val response = apiService.createCustomerOrder(request)

                            if (response.isSuccessful && response.body()?.status == "success") {
                                val responseBody = response.body()
                                val serverOrderId = responseBody?.data?.get("id_hoa_don")?.toString()
                                if (serverOrderId != null && serverOrderId.isNotEmpty()) {
                                    orderId = serverOrderId
                                } else {
                                    orderId = "ORD" + System.currentTimeMillis()
                                }
                                onConfirmPayment(orderId ?: "")
                            } else {
                                errorMessage = response.body()?.message ?: "Thanh toán thất bại"
                            }
                        } catch (e: Exception) {
                            errorMessage = "Lỗi mạng: ${e.message}"
                        } finally {
                            isProcessing = false
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = !isProcessing,
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Text(
                        "Đã Chuyển Khoản",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
