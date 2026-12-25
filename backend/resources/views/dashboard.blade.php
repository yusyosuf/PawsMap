<!DOCTYPE html>
<html lang="en">

<head>
    <meta charset="UTF-8">

    <meta name="viewport"
          content="width=device-width, initial-scale=1.0">

    <title>PawsMap | Community Board</title>

    <!-- Favicon -->
    <link rel="icon"
          href="{{ asset('images/pawsmap_logo.png') }}">

    <!-- Google Fonts -->
    <link rel="preconnect"
          href="https://fonts.googleapis.com">

    <link rel="preconnect"
          href="https://fonts.gstatic.com"
          crossorigin>

    <link href="https://fonts.googleapis.com/css2?family=Nunito:wght@400;500;600;700;800;900&display=swap"
          rel="stylesheet">

    <!-- Custom CSS -->
    <link rel="stylesheet"
          href="{{ asset('css/dashboard.css') }}">
</head>

<body>

    <!-- Navigation Bar -->
    <header class="navbar">

        <div class="navbar-container">

            <a href="{{ route('dashboard') }}" class="brand">

                <img src="{{ asset('images/pawsmap_logo.png') }}"
                     alt="PawsMap Logo"
                     class="brand-logo">

                <div class="brand-text">
                    <h1>PawsMap</h1>
                    <span>Every Paw Matters</span>
                </div>

            </a>

            <nav class="nav-links">

                <a href="{{ route('dashboard') }}"
                   class="nav-link active">

                    <i data-lucide="layout-dashboard"></i>
                    Community Board

                </a>

                <a href="https://github.com/yusyosuf/PawsMap"
                   target="_blank"
                   rel="noopener noreferrer"
                   class="nav-link">

                    <i data-lucide="github"></i>
                    GitHub

                </a>

            </nav>

        </div>

    </header>

    <!-- Main Content -->
    <main class="main-container">

        <!-- Page Heading -->
        <section class="page-heading">

            <div>

                <h2>Community Board</h2>

                <p>
                    Discover animal reports and help make a
                    difference in your community.
                </p>

            </div>

            <a href="{{ request()->fullUrl() }}"
               class="refresh-btn">

                <i data-lucide="refresh-cw"></i>
                Refresh

            </a>

        </section>

        <!-- Dashboard Statistics -->
        <section class="stats-grid">

            <!-- Total Reports -->
            <a href="{{ route('dashboard') }}"
               class="stat-card stat-total">

                <div class="stat-icon">
                    <i data-lucide="paw-print"></i>
                </div>

                <div class="stat-content">

                    <span>Total Reports</span>

                    <h3>{{ number_format($totalReports) }}</h3>

                </div>

            </a>

            <!-- Needs Help -->
            <a href="{{ route('dashboard', ['category' => 'Needs Help']) }}"
               class="stat-card stat-help">

                <div class="stat-icon">
                    <i data-lucide="cross"></i>
                </div>

                <div class="stat-content">

                    <span>Needs Help</span>

                    <h3>{{ number_format($needsHelp) }}</h3>

                </div>

            </a>

            <!-- Feeding Spot -->
            <a href="{{ route('dashboard', ['category' => 'Feeding Spot']) }}"
               class="stat-card stat-feeding">

                <div class="stat-icon">
                    <i data-lucide="utensils"></i>
                </div>

                <div class="stat-content">

                    <span>Feeding Spot</span>

                    <h3>{{ number_format($feedingSpot) }}</h3>

                </div>

            </a>

            <!-- Up for Adoption -->
            <a href="{{ route('dashboard', ['category' => 'Up for Adoption']) }}"
               class="stat-card stat-adoption">

                <div class="stat-icon">
                    <i data-lucide="heart"></i>
                </div>

                <div class="stat-content">

                    <span>Up for Adoption</span>

                    <h3>{{ number_format($upForAdoption) }}</h3>

                </div>

            </a>

        </section>

        <!-- Search and Filter -->
        <section class="filter-section">

            <form action="{{ route('dashboard') }}"
                  method="GET"
                  class="filter-form">

                <!-- Search -->
                <div class="search-box">

                    <i data-lucide="search"></i>

                    <input type="search"
                           name="search"
                           aria-label="Search reports"
                           placeholder="Search reports, locations or names..."
                           maxlength="255"
                           value="{{ request('search') }}">

                </div>

                <!-- Category Filter -->
                <div class="filter-box">

                    <i data-lucide="sliders-horizontal"></i>

                    <select name="category"
                            aria-label="Filter by category">

                        <option value="">
                            All Categories
                        </option>

                        <option value="Needs Help"
                            @selected(request('category') === 'Needs Help')>
                            Needs Help
                        </option>

                        <option value="Feeding Spot"
                            @selected(request('category') === 'Feeding Spot')>
                            Feeding Spot
                        </option>

                        <option value="Up for Adoption"
                            @selected(request('category') === 'Up for Adoption')>
                            Up for Adoption
                        </option>

                    </select>

                </div>

                <!-- Date Filter -->
                <div class="filter-box">

                    <i data-lucide="calendar-days"></i>

                    <input type="date"
                           name="date"
                           aria-label="Filter by date"
                           value="{{ request('date') }}">

                </div>

                <!-- Apply Filter -->
                <button type="submit" class="apply-btn">

                    <i data-lucide="search"></i>
                    Search

                </button>

                <!-- Reset Filter -->
                <a href="{{ route('dashboard') }}"
                   class="reset-btn"
                   aria-label="Reset filters"
                   title="Reset filters">

                    <i data-lucide="rotate-ccw"></i>

                </a>

            </form>

            @if ($errors->any())

                <div class="filter-error" role="alert">
                    {{ $errors->first() }}
                </div>

            @endif

        </section>

        <!-- Report Section Heading -->
        <section class="reports-heading">

            <div>

                <h3>Animal Reports</h3>

                <p>
                    Showing {{ $reports->count() }}
                    of {{ $reports->total() }} reports
                </p>

            </div>

            <div class="sort-label">

                <i data-lucide="arrow-down-wide-narrow"></i>
                Latest first

            </div>

        </section>

        <!-- Animal Report Cards -->
        <section class="reports-grid">

            @forelse ($reports as $report)

                @php

                    $categoryClass = match ($report->category) {
                        'Needs Help' => 'help',
                        'Feeding Spot' => 'feeding',
                        'Up for Adoption' => 'adoption',
                        default => 'other'
                    };

                    $categoryIcon = match ($report->category) {
                        'Needs Help' => 'cross',
                        'Feeding Spot' => 'utensils',
                        'Up for Adoption' => 'heart',
                        default => 'paw-print'
                    };

                    $reportDate = $report->created_at
                        ?->copy()
                        ->timezone('Asia/Kuala_Lumpur');

                @endphp

                <article class="report-card report-{{ $categoryClass }}">

                    <!-- Card Header -->
                    <div class="report-top">

                        <div class="category-badge">

                            <i data-lucide="{{ $categoryIcon }}"></i>

                            {{ $report->category }}

                        </div>

                        <span class="report-id">
                            #{{ str_pad($report->id, 3, '0', STR_PAD_LEFT) }}
                        </span>

                    </div>

                    <!-- Location -->
                    <div class="report-location">

                        <i data-lucide="map-pin"></i>

                        <h4>{{ $report->location }}</h4>

                    </div>

                    <!-- Description -->
                    <p class="report-description">
                        {{ $report->description }}
                    </p>

                    <!-- Reporter Information -->
                    <div class="report-meta">

                        <div class="reporter">

                            <div class="avatar">

                                {{ mb_strtoupper(
                                    mb_substr($report->username, 0, 1)
                                ) }}

                            </div>

                            <div>

                                <strong>
                                    {{ $report->username }}
                                </strong>

                                <span>
                                    {{ $reportDate?->format('d M Y, g:i A') ?? 'Unavailable' }}
                                </span>

                            </div>

                        </div>

                    </div>

                    <!-- View Details Button -->
                    <button type="button"
                            class="details-btn"
                            data-dialog="report-{{ $report->id }}">

                        View Details

                        <i data-lucide="arrow-right"></i>

                    </button>

                </article>

                <!-- Report Details Modal -->
                <dialog id="report-{{ $report->id }}"
                        class="report-modal report-{{ $categoryClass }}"
                        aria-labelledby="title-{{ $report->id }}">

                    <div class="modal-content">

                        <div class="modal-header">

                            <div class="category-badge">

                                <i data-lucide="{{ $categoryIcon }}"></i>

                                {{ $report->category }}

                            </div>

                            <form method="dialog">

                                <button class="close-modal"
                                        aria-label="Close report details">

                                    <i data-lucide="x"></i>

                                </button>

                            </form>

                        </div>

                        <h3 id="title-{{ $report->id }}">
                            Report Details
                        </h3>

                        <div class="detail-group">

                            <span>Description</span>

                            <p>{{ $report->description }}</p>

                        </div>

                        <div class="detail-group">

                            <span>Reported By</span>

                            <p>{{ $report->username }}</p>

                        </div>

                        <div class="detail-group">

                            <span>Date and Time</span>

                            <p>{{ $reportDate?->format('d F Y, g:i A') ?? 'Unavailable' }} (MYT)</p>

                        </div>

                        <div class="detail-group">

                            <span>Report Location</span>

                            <p>{{ $report->location }}</p>

                        </div>

                        <div class="coordinates-grid">

                            <div class="detail-group">

                                <span>Latitude</span>

                                <p>{{ $report->latitude }}</p>

                            </div>

                            <div class="detail-group">

                                <span>Longitude</span>

                                <p>{{ $report->longitude }}</p>

                            </div>

                        </div>

                        <div class="detail-group">

                            <span>Device Information</span>

                            <p>{{ $report->device_info }}</p>

                        </div>

                        <a href="https://www.google.com/maps/search/?api=1&query={{ $report->latitude }},{{ $report->longitude }}"
                           target="_blank"
                           rel="noopener noreferrer"
                           class="map-btn">

                            <i data-lucide="map-pin"></i>

                            View on Google Maps

                        </a>

                    </div>

                </dialog>

            @empty

                <!-- Empty State -->
                <div class="empty-state">

                    <i data-lucide="search-x"></i>

                    <h3>No reports found</h3>

                    <p>
                        Try adjusting your search or filters.
                    </p>

                    <a href="{{ route('dashboard') }}">
                        Clear filters
                    </a>

                </div>

            @endforelse

        </section>

        <!-- Pagination -->
        @if ($reports->hasPages())

            <nav class="pagination"
                 aria-label="Report pagination">

                @if ($reports->onFirstPage())

                    <span class="page-disabled">
                        Previous
                    </span>

                @else

                    <a href="{{ $reports->previousPageUrl() }}">
                        Previous
                    </a>

                @endif

                <span>
                    Page {{ $reports->currentPage() }}
                    of {{ $reports->lastPage() }}
                </span>

                @if ($reports->hasMorePages())

                    <a href="{{ $reports->nextPageUrl() }}">
                        Next
                    </a>

                @else

                    <span class="page-disabled">
                        Next
                    </span>

                @endif

            </nav>

        @endif

    </main>

    <!-- Footer -->
    <footer class="footer">

        <p>© 2026 PawsMap. All rights reserved.</p>

        <p>ICT602 · Universiti Teknologi MARA</p>

    </footer>

    <!-- Lucide Icons -->
    <script src="https://unpkg.com/lucide@0.468.0/dist/umd/lucide.min.js"></script>

    <!-- Custom JavaScript -->
    <script src="{{ asset('js/dashboard.js') }}"></script>

</body>

</html>