package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import kotlin.math.abs

object RealLogoProvider {

    data class LogoMetadata(
        val logoUrl: String,
        val domain: String,
        val fallbackMonogram: String,
        val fallbackSubtitle: String,
        val gradientColors: List<Color>,
        val isMutualFund: Boolean = false
    )

    /**
     * Resolves the real logo and domain metadata for any Indian stock (NSE/BSE),
     * mutual fund, MCX commodity, US stock, or cryptocurrency.
     */
    fun resolveLogo(symbol: String, name: String = ""): LogoMetadata {
        val symUpper = symbol.uppercase().trim()
        val nameUpper = name.uppercase().trim()
        val combined = "$symUpper $nameUpper"

        // 1. MUTUAL FUNDS
        if (combined.contains("MUTUAL") || combined.contains("FUND") || combined.contains("MUTF") ||
            combined.contains("AMFI") || combined.contains("ETF") || combined.contains("INDEX") ||
            combined.contains("FLEXI") || combined.contains("EMERGING") || combined.contains("PRUDENTIAL") ||
            combined.contains("NIPPON") || combined.contains("PARAG") || combined.contains("MIRAE") ||
            combined.contains("QUANT") || combined.contains("UTI")
        ) {
            return when {
                combined.contains("PARAG") || combined.contains("PPFAS") -> LogoMetadata(
                    logoUrl = "https://www.google.com/s2/favicons?domain=amc.ppfas.com&sz=128",
                    domain = "amc.ppfas.com",
                    fallbackMonogram = "PPFAS",
                    fallbackSubtitle = "Mutual Fund",
                    gradientColors = listOf(Color(0xFF831843), Color(0xFFBE185D)),
                    isMutualFund = true
                )
                combined.contains("SBI") -> LogoMetadata(
                    logoUrl = "https://www.google.com/s2/favicons?domain=sbimf.com&sz=128",
                    domain = "sbimf.com",
                    fallbackMonogram = "SBI MF",
                    fallbackSubtitle = "Mutual Fund",
                    gradientColors = listOf(Color(0xFF0C4A6E), Color(0xFF0284C7)),
                    isMutualFund = true
                )
                combined.contains("HDFC") -> LogoMetadata(
                    logoUrl = "https://www.google.com/s2/favicons?domain=hdfcfund.com&sz=128",
                    domain = "hdfcfund.com",
                    fallbackMonogram = "HDFC MF",
                    fallbackSubtitle = "Mutual Fund",
                    gradientColors = listOf(Color(0xFF1E1B4B), Color(0xFF1D4ED8)),
                    isMutualFund = true
                )
                combined.contains("ICICI") || combined.contains("PRUDENTIAL") -> LogoMetadata(
                    logoUrl = "https://www.google.com/s2/favicons?domain=icicipruamc.com&sz=128",
                    domain = "icicipruamc.com",
                    fallbackMonogram = "ICICI MF",
                    fallbackSubtitle = "Mutual Fund",
                    gradientColors = listOf(Color(0xFF7C2D12), Color(0xFFEA580C)),
                    isMutualFund = true
                )
                combined.contains("NIPPON") -> LogoMetadata(
                    logoUrl = "https://www.google.com/s2/favicons?domain=nipponindiamf.com&sz=128",
                    domain = "nipponindiamf.com",
                    fallbackMonogram = "NIPPON",
                    fallbackSubtitle = "Mutual Fund",
                    gradientColors = listOf(Color(0xFF7F1D1D), Color(0xFFDC2626)),
                    isMutualFund = true
                )
                combined.contains("QUANT") -> LogoMetadata(
                    logoUrl = "https://www.google.com/s2/favicons?domain=quantmutual.com&sz=128",
                    domain = "quantmutual.com",
                    fallbackMonogram = "QUANT",
                    fallbackSubtitle = "Mutual Fund",
                    gradientColors = listOf(Color(0xFF064E3B), Color(0xFF059669)),
                    isMutualFund = true
                )
                combined.contains("MIRAE") -> LogoMetadata(
                    logoUrl = "https://www.google.com/s2/favicons?domain=miraeassetmf.co.in&sz=128",
                    domain = "miraeassetmf.co.in",
                    fallbackMonogram = "MIRAE",
                    fallbackSubtitle = "Mutual Fund",
                    gradientColors = listOf(Color(0xFF1E293B), Color(0xFF3B82F6)),
                    isMutualFund = true
                )
                combined.contains("AXIS") -> LogoMetadata(
                    logoUrl = "https://www.google.com/s2/favicons?domain=axismf.com&sz=128",
                    domain = "axismf.com",
                    fallbackMonogram = "AXIS MF",
                    fallbackSubtitle = "Mutual Fund",
                    gradientColors = listOf(Color(0xFF831843), Color(0xFF9D174D)),
                    isMutualFund = true
                )
                combined.contains("KOTAK") -> LogoMetadata(
                    logoUrl = "https://www.google.com/s2/favicons?domain=kotakmf.com&sz=128",
                    domain = "kotakmf.com",
                    fallbackMonogram = "KOTAK MF",
                    fallbackSubtitle = "Mutual Fund",
                    gradientColors = listOf(Color(0xFF7F1D1D), Color(0xFFB91C1C)),
                    isMutualFund = true
                )
                combined.contains("UTI") -> LogoMetadata(
                    logoUrl = "https://www.google.com/s2/favicons?domain=utimf.com&sz=128",
                    domain = "utimf.com",
                    fallbackMonogram = "UTI MF",
                    fallbackSubtitle = "Mutual Fund",
                    gradientColors = listOf(Color(0xFF14532D), Color(0xFF16A34A)),
                    isMutualFund = true
                )
                combined.contains("TATA") -> LogoMetadata(
                    logoUrl = "https://www.google.com/s2/favicons?domain=tatamutualfund.com&sz=128",
                    domain = "tatamutualfund.com",
                    fallbackMonogram = "TATA MF",
                    fallbackSubtitle = "Mutual Fund",
                    gradientColors = listOf(Color(0xFF0B192C), Color(0xFF1E3E62)),
                    isMutualFund = true
                )
                else -> {
                    val firstWord = nameUpper.split(" ").firstOrNull() ?: "MF"
                    LogoMetadata(
                        logoUrl = "https://www.google.com/s2/favicons?domain=amfiindia.com&sz=128",
                        domain = "amfiindia.com",
                        fallbackMonogram = firstWord.take(5),
                        fallbackSubtitle = "Mutual Fund",
                        gradientColors = listOf(Color(0xFF1E1B4B), Color(0xFF4F46E5)),
                        isMutualFund = true
                    )
                }
            }
        }

        // 2. INDIAN EQUITIES (NSE & BSE)
        when {
            combined.contains("RELIANCE") || combined.contains("RIL") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=ril.com&sz=128",
                domain = "ril.com",
                fallbackMonogram = "RIL",
                fallbackSubtitle = "Energy",
                gradientColors = listOf(Color(0xFF4A0E17), Color(0xFF8B0000))
            )
            combined.contains("TATAMOTORS") || (combined.contains("TATA") && combined.contains("MOTORS")) -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=tatamotors.com&sz=128",
                domain = "tatamotors.com",
                fallbackMonogram = "TATA",
                fallbackSubtitle = "Motors",
                gradientColors = listOf(Color(0xFF0B192C), Color(0xFF1E3E62))
            )
            combined.contains("TATASTEEL") || (combined.contains("TATA") && combined.contains("STEEL")) -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=tatasteel.com&sz=128",
                domain = "tatasteel.com",
                fallbackMonogram = "TATA",
                fallbackSubtitle = "Steel",
                gradientColors = listOf(Color(0xFF1E293B), Color(0xFF334155))
            )
            combined.contains("TCS") || combined.contains("CONSULTANCY") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=tcs.com&sz=128",
                domain = "tcs.com",
                fallbackMonogram = "TCS",
                fallbackSubtitle = "IT Services",
                gradientColors = listOf(Color(0xFF2E0249), Color(0xFF570A57))
            )
            combined.contains("HDFCBANK") || (combined.contains("HDFC") && combined.contains("BANK")) -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=hdfcbank.com&sz=128",
                domain = "hdfcbank.com",
                fallbackMonogram = "HDFC",
                fallbackSubtitle = "Banking",
                gradientColors = listOf(Color(0xFF0F172A), Color(0xFF1E3A8A))
            )
            combined.contains("INFY") || combined.contains("INFOSYS") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=infosys.com&sz=128",
                domain = "infosys.com",
                fallbackMonogram = "INFY",
                fallbackSubtitle = "IT Tech",
                gradientColors = listOf(Color(0xFF082F49), Color(0xFF0284C7))
            )
            combined.contains("SBIN") || (combined.contains("STATE BANK") && combined.contains("INDIA")) -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=sbi.co.in&sz=128",
                domain = "sbi.co.in",
                fallbackMonogram = "SBI",
                fallbackSubtitle = "Banking",
                gradientColors = listOf(Color(0xFF083344), Color(0xFF0E7490))
            )
            combined.contains("ICICIBANK") || (combined.contains("ICICI") && combined.contains("BANK")) -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=icicibank.com&sz=128",
                domain = "icicibank.com",
                fallbackMonogram = "ICICI",
                fallbackSubtitle = "Banking",
                gradientColors = listOf(Color(0xFF431407), Color(0xFFC2410C))
            )
            combined.contains("BHARTIARTL") || combined.contains("AIRTEL") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=airtel.in&sz=128",
                domain = "airtel.in",
                fallbackMonogram = "AIRTEL",
                fallbackSubtitle = "Telecom",
                gradientColors = listOf(Color(0xFF7F1D1D), Color(0xFFEF4444))
            )
            combined.contains("ITC") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=itcportal.com&sz=128",
                domain = "itcportal.com",
                fallbackMonogram = "ITC",
                fallbackSubtitle = "FMCG",
                gradientColors = listOf(Color(0xFF1E293B), Color(0xFFD97706))
            )
            combined.contains("LT") || combined.contains("LARSEN") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=larsentoubro.com&sz=128",
                domain = "larsentoubro.com",
                fallbackMonogram = "L&T",
                fallbackSubtitle = "Infra",
                gradientColors = listOf(Color(0xFF0F172A), Color(0xFF2563EB))
            )
            combined.contains("BAJFINANCE") || combined.contains("BAJAJ") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=bajajfinserv.in&sz=128",
                domain = "bajajfinserv.in",
                fallbackMonogram = "BAJAJ",
                fallbackSubtitle = "Finance",
                gradientColors = listOf(Color(0xFF1E1B4B), Color(0xFF4338CA))
            )
            combined.contains("MARUTI") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=marutisuzuki.com&sz=128",
                domain = "marutisuzuki.com",
                fallbackMonogram = "MARUTI",
                fallbackSubtitle = "Auto",
                gradientColors = listOf(Color(0xFF0F172A), Color(0xFF0284C7))
            )
            combined.contains("SUNPHARMA") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=sunpharma.com&sz=128",
                domain = "sunpharma.com",
                fallbackMonogram = "SUN",
                fallbackSubtitle = "Pharma",
                gradientColors = listOf(Color(0xFF451A03), Color(0xFFF59E0B))
            )
            combined.contains("TITAN") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=titancompany.in&sz=128",
                domain = "titancompany.in",
                fallbackMonogram = "TITAN",
                fallbackSubtitle = "Consumer",
                gradientColors = listOf(Color(0xFF2E0249), Color(0xFF6B21A8))
            )
            combined.contains("AXISBANK") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=axisbank.com&sz=128",
                domain = "axisbank.com",
                fallbackMonogram = "AXIS",
                fallbackSubtitle = "Banking",
                gradientColors = listOf(Color(0xFF831843), Color(0xFFBE185D))
            )
            combined.contains("ZOMATO") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=zomato.com&sz=128",
                domain = "zomato.com",
                fallbackMonogram = "ZOMATO",
                fallbackSubtitle = "Delivery",
                gradientColors = listOf(Color(0xFF7F1D1D), Color(0xFFDC2626))
            )
            combined.contains("SUZLON") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=suzlon.com&sz=128",
                domain = "suzlon.com",
                fallbackMonogram = "SUZLON",
                fallbackSubtitle = "Green Energy",
                gradientColors = listOf(Color(0xFF064E3B), Color(0xFF10B981))
            )
            combined.contains("PAYTM") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=paytm.com&sz=128",
                domain = "paytm.com",
                fallbackMonogram = "PAYTM",
                fallbackSubtitle = "Fintech",
                gradientColors = listOf(Color(0xFF082F49), Color(0xFF0284C7))
            )
            combined.contains("21STCENMGM") || combined.contains("CENTURY MANAGEMENT") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=tcms.bz&sz=128",
                domain = "tcms.bz",
                fallbackMonogram = "21ST",
                fallbackSubtitle = "BSE",
                gradientColors = listOf(Color(0xFF1E1B4B), Color(0xFF3B82F6))
            )
            combined.contains("20MICRONS") || combined.contains("MICRONS") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=20microns.com&sz=128",
                domain = "20microns.com",
                fallbackMonogram = "20M",
                fallbackSubtitle = "BSE",
                gradientColors = listOf(Color(0xFF064E3B), Color(0xFF059669))
            )
            combined.contains("YESBANK") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=yesbank.in&sz=128",
                domain = "yesbank.in",
                fallbackMonogram = "YES",
                fallbackSubtitle = "Banking",
                gradientColors = listOf(Color(0xFF0C4A6E), Color(0xFF0369A1))
            )
            combined.contains("IDEA") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=myvi.in&sz=128",
                domain = "myvi.in",
                fallbackMonogram = "VI",
                fallbackSubtitle = "Telecom",
                gradientColors = listOf(Color(0xFF7F1D1D), Color(0xFFF59E0B))
            )
        }

        // 3. US & GLOBAL EQUITIES
        when {
            combined.contains("AAPL") || combined.contains("APPLE") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=apple.com&sz=128",
                domain = "apple.com",
                fallbackMonogram = "AAPL",
                fallbackSubtitle = "Tech",
                gradientColors = listOf(Color(0xFF18181B), Color(0xFF3F3F46))
            )
            combined.contains("TSLA") || combined.contains("TESLA") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=tesla.com&sz=128",
                domain = "tesla.com",
                fallbackMonogram = "TSLA",
                fallbackSubtitle = "Auto",
                gradientColors = listOf(Color(0xFF4C0519), Color(0xFFE11D48))
            )
            combined.contains("NVDA") || combined.contains("NVIDIA") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=nvidia.com&sz=128",
                domain = "nvidia.com",
                fallbackMonogram = "NVDA",
                fallbackSubtitle = "Semis",
                gradientColors = listOf(Color(0xFF052E16), Color(0xFF16A34A))
            )
            combined.contains("AMZN") || combined.contains("AMAZON") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=amazon.com&sz=128",
                domain = "amazon.com",
                fallbackMonogram = "AMZN",
                fallbackSubtitle = "Commerce",
                gradientColors = listOf(Color(0xFF1E293B), Color(0xFFD97706))
            )
            combined.contains("MSFT") || combined.contains("MICROSOFT") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=microsoft.com&sz=128",
                domain = "microsoft.com",
                fallbackMonogram = "MSFT",
                fallbackSubtitle = "Software",
                gradientColors = listOf(Color(0xFF0F172A), Color(0xFF2563EB))
            )
            combined.contains("GOOG") || combined.contains("ALPHABET") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=google.com&sz=128",
                domain = "google.com",
                fallbackMonogram = "GOOG",
                fallbackSubtitle = "Search",
                gradientColors = listOf(Color(0xFF1E293B), Color(0xFF475569))
            )
            combined.contains("META") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=meta.com&sz=128",
                domain = "meta.com",
                fallbackMonogram = "META",
                fallbackSubtitle = "Social",
                gradientColors = listOf(Color(0xFF0F172A), Color(0xFF0284C7))
            )
            combined.contains("AMD") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=amd.com&sz=128",
                domain = "amd.com",
                fallbackMonogram = "AMD",
                fallbackSubtitle = "Semis",
                gradientColors = listOf(Color(0xFF18181B), Color(0xFFEF4444))
            )
            combined.contains("PLTR") || combined.contains("PALANTIR") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=palantir.com&sz=128",
                domain = "palantir.com",
                fallbackMonogram = "PLTR",
                fallbackSubtitle = "Data",
                gradientColors = listOf(Color(0xFF18181B), Color(0xFF52525B))
            )
            combined.contains("COIN") || combined.contains("COINBASE") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=coinbase.com&sz=128",
                domain = "coinbase.com",
                fallbackMonogram = "COIN",
                fallbackSubtitle = "Exchange",
                gradientColors = listOf(Color(0xFF0F172A), Color(0xFF2563EB))
            )
        }

        // 4. CRYPTO ASSETS
        when {
            combined.contains("BTC") || combined.contains("BITCOIN") -> return LogoMetadata(
                logoUrl = "https://assets.coingecko.com/coins/images/1/large/bitcoin.png",
                domain = "bitcoin.org",
                fallbackMonogram = "BTC",
                fallbackSubtitle = "Crypto",
                gradientColors = listOf(Color(0xFF451A03), Color(0xFFD97706))
            )
            combined.contains("ETH") || combined.contains("ETHEREUM") -> return LogoMetadata(
                logoUrl = "https://assets.coingecko.com/coins/images/279/large/ethereum.png",
                domain = "ethereum.org",
                fallbackMonogram = "ETH",
                fallbackSubtitle = "Crypto",
                gradientColors = listOf(Color(0xFF1E1B4B), Color(0xFF6D28D9))
            )
            combined.contains("SOL") || combined.contains("SOLANA") -> return LogoMetadata(
                logoUrl = "https://assets.coingecko.com/coins/images/4128/large/solana.png",
                domain = "solana.com",
                fallbackMonogram = "SOL",
                fallbackSubtitle = "Crypto",
                gradientColors = listOf(Color(0xFF3B0764), Color(0xFF06B6D4))
            )
            combined.contains("XRP") || combined.contains("RIPPLE") -> return LogoMetadata(
                logoUrl = "https://assets.coingecko.com/coins/images/44/large/xrp-symbol-white-128.png",
                domain = "ripple.com",
                fallbackMonogram = "XRP",
                fallbackSubtitle = "Crypto",
                gradientColors = listOf(Color(0xFF18181B), Color(0xFF3B82F6))
            )
            combined.contains("DOGE") -> return LogoMetadata(
                logoUrl = "https://assets.coingecko.com/coins/images/5/large/dogecoin.png",
                domain = "dogecoin.com",
                fallbackMonogram = "DOGE",
                fallbackSubtitle = "Crypto",
                gradientColors = listOf(Color(0xFF451A03), Color(0xFFEAB308))
            )
        }

        // 5. MCX COMMODITIES
        when {
            combined.contains("GOLD") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=mcxindia.com&sz=128",
                domain = "mcxindia.com",
                fallbackMonogram = "GOLD",
                fallbackSubtitle = "MCX",
                gradientColors = listOf(Color(0xFF451A03), Color(0xFFEAB308))
            )
            combined.contains("SILVER") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=mcxindia.com&sz=128",
                domain = "mcxindia.com",
                fallbackMonogram = "SLVR",
                fallbackSubtitle = "MCX",
                gradientColors = listOf(Color(0xFF334155), Color(0xFF94A3B8))
            )
            combined.contains("CRUDEOIL") || combined.contains("CRUDE") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=mcxindia.com&sz=128",
                domain = "mcxindia.com",
                fallbackMonogram = "OIL",
                fallbackSubtitle = "MCX",
                gradientColors = listOf(Color(0xFF1E293B), Color(0xFF0F172A))
            )
            combined.contains("NATURALGAS") || combined.contains("GAS") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=mcxindia.com&sz=128",
                domain = "mcxindia.com",
                fallbackMonogram = "GAS",
                fallbackSubtitle = "MCX",
                gradientColors = listOf(Color(0xFF0C4A6E), Color(0xFF0284C7))
            )
            combined.contains("COPPER") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=mcxindia.com&sz=128",
                domain = "mcxindia.com",
                fallbackMonogram = "CU",
                fallbackSubtitle = "MCX",
                gradientColors = listOf(Color(0xFF451A03), Color(0xFFC2410C))
            )
            combined.contains("ZINC") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=mcxindia.com&sz=128",
                domain = "mcxindia.com",
                fallbackMonogram = "ZN",
                fallbackSubtitle = "MCX",
                gradientColors = listOf(Color(0xFF1E293B), Color(0xFF64748B))
            )
            combined.contains("ALUMINIUM") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=mcxindia.com&sz=128",
                domain = "mcxindia.com",
                fallbackMonogram = "AL",
                fallbackSubtitle = "MCX",
                gradientColors = listOf(Color(0xFF1E293B), Color(0xFF94A3B8))
            )
            combined.contains("LEAD") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=mcxindia.com&sz=128",
                domain = "mcxindia.com",
                fallbackMonogram = "PB",
                fallbackSubtitle = "MCX",
                gradientColors = listOf(Color(0xFF18181B), Color(0xFF475569))
            )
        }

        // 6. FOREX
        when {
            combined.contains("EURUSD") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=ecb.europa.eu&sz=128",
                domain = "ecb.europa.eu",
                fallbackMonogram = "€/$",
                fallbackSubtitle = "Forex",
                gradientColors = listOf(Color(0xFF1E1B4B), Color(0xFF2563EB))
            )
            combined.contains("GBPUSD") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=bankofengland.co.uk&sz=128",
                domain = "bankofengland.co.uk",
                fallbackMonogram = "£/$",
                fallbackSubtitle = "Forex",
                gradientColors = listOf(Color(0xFF4C0519), Color(0xFFBE123C))
            )
            combined.contains("USDINR") -> return LogoMetadata(
                logoUrl = "https://www.google.com/s2/favicons?domain=rbi.org.in&sz=128",
                domain = "rbi.org.in",
                fallbackMonogram = "$/₹",
                fallbackSubtitle = "Forex",
                gradientColors = listOf(Color(0xFF0F172A), Color(0xFF0284C7))
            )
        }

        // 7. DYNAMIC GENERAL STOCKS (NSE, BSE, GLOBAL)
        val cleanTicker = symUpper.removePrefix("NSE:").removePrefix("BSE:").removePrefix("MCX:").replace("1!", "").trim()
        val guessDomain = when {
            symUpper.startsWith("NSE:") || symUpper.startsWith("BSE:") -> "${cleanTicker.lowercase()}.com"
            else -> "${cleanTicker.lowercase()}.com"
        }
        val hash = abs(symUpper.hashCode())
        val paletteList = listOf(
            listOf(Color(0xFF0B192C), Color(0xFF1E3E62)), // Sapphire Navy
            listOf(Color(0xFF064E3B), Color(0xFF10B981)), // Emerald Pine
            listOf(Color(0xFF3B0764), Color(0xFF8B5CF6)), // Violet Amethyst
            listOf(Color(0xFF4C0519), Color(0xFFF43F5E)), // Rose Crimson
            listOf(Color(0xFF083344), Color(0xFF06B6D4)), // Cyan Teal
            listOf(Color(0xFF451A03), Color(0xFFF59E0B)), // Amber Sunset
            listOf(Color(0xFF1E1B4B), Color(0xFF4F46E5)), // Indigo Electric
            listOf(Color(0xFF2E0249), Color(0xFFD946EF))  // Magenta Royal
        )
        val chosenGradient = paletteList[hash % paletteList.size]
        val derivedMonogram = cleanTicker.take(4)

        return LogoMetadata(
            logoUrl = "https://www.google.com/s2/favicons?domain=$guessDomain&sz=128",
            domain = guessDomain,
            fallbackMonogram = derivedMonogram,
            fallbackSubtitle = if (symUpper.startsWith("BSE:")) "BSE" else if (symUpper.startsWith("NSE:")) "NSE" else "Equity",
            gradientColors = chosenGradient
        )
    }
}

/**
 * Reusable Real Logo Component:
 * Asynchronously streams the authentic real logo from Google/CoinGecko/AMC CDNs,
 * framed in a sleek rounded container with smooth placeholder and fallback support.
 */
@Composable
fun RealStockOrFundLogo(
    symbol: String,
    name: String = "",
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    shape: Shape = RoundedCornerShape(12.dp)
) {
    val meta = remember(symbol, name) {
        RealLogoProvider.resolveLogo(symbol, name)
    }
    val context = LocalContext.current

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Color(0xFF1E222D))
            .border(1.dp, Color(0xFF2A2E39), shape),
        contentAlignment = Alignment.Center
    ) {
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(context)
                .data(meta.logoUrl)
                .crossfade(true)
                .memoryCacheKey(meta.logoUrl)
                .diskCacheKey(meta.logoUrl)
                .build(),
            contentDescription = "$name logo",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(if (size > 36.dp) 6.dp else 4.dp),
            loading = {
                // Sleek dark corporate placeholder
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(shape)
                        .background(Color(0xFF1E222D)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = meta.fallbackMonogram,
                        color = com.example.ui.theme.TextWhite.copy(alpha = 0.85f),
                        fontSize = if (size > 36.dp) 11.sp else 9.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            },
            error = {
                // Authentic clean market ticket fallback
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(shape)
                        .background(Color(0xFF1E222D))
                        .padding(2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = meta.fallbackMonogram,
                        color = com.example.ui.theme.TextWhite,
                        fontSize = if (meta.fallbackMonogram.length > 3) (if (size > 36.dp) 11.sp else 9.sp) else (if (size > 36.dp) 13.sp else 10.sp),
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        )
    }
}
