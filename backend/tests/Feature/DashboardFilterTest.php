<?php

namespace Tests\Feature;

use App\Models\Report;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\DB;
use Tests\TestCase;

class DashboardFilterTest extends TestCase
{
    use RefreshDatabase;

    protected function beforeRefreshingDatabase(): void
    {
        $db = DB::connection();

        if (!app()->environment('testing')
            || $db->getDriverName() !== 'sqlite'
            || $db->getDatabaseName() !== ':memory:') {
            throw new \RuntimeException('Expected SQLite in memory');
        }
    }

    private function sample(string $name, string $place,
        string $category, string $utc): Report
    {
        $report = new Report([
            'username' => $name,
            'location' => $place,
            'category' => $category,
            'description' => 'Demo animal report',
            'latitude' => 3.0699,
            'longitude' => 101.5037,
            'device_info' => 'Test device',
        ]);

        $report->created_at = $utc;
        $report->save();

        return $report;
    }

    private function verifyFilter(array $query, bool $empty = false): void
    {
        $hit = $this->sample('Mira', 'Melati', 'Feeding Spot',
            '2026-12-24 16:00:00');

        $this->sample('Dani', 'Seroja', 'Needs Help',
            '2026-12-24 15:59:59');

        $response = $this->get(route('dashboard', $query));
        $response->assertOk();

        $ids = $response->viewData('reports')->getCollection()->modelKeys();

        $this->assertSame($empty ? [] : [$hit->id], $ids);

        if ($empty) {
            $response->assertSee('No reports found');
        }
    }

    public function test_search_by_username(): void
    {
        $this->verifyFilter(['search' => 'Mira']);
    }

    public function test_search_by_location(): void
    {
        $this->verifyFilter(['search' => 'Melati']);
    }

    public function test_category_filter(): void
    {
        $this->verifyFilter(['category' => 'Feeding Spot']);
    }

    public function test_malaysia_date_boundary(): void
    {
        $this->verifyFilter(['date' => '2026-12-25']);
    }

    public function test_unknown_search(): void
    {
        $this->verifyFilter(['search' => 'ZZZ404'], true);
    }
}

