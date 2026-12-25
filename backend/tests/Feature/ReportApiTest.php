<?php

namespace Tests\Feature;

use App\Models\Report;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\DB;
use Tests\TestCase;

class ReportApiTest extends TestCase
{
    use RefreshDatabase;

    /**
     * Ensure tests only run on an in-memory SQLite database.
     */
    protected function beforeRefreshingDatabase(): void
    {
        if (
            !app()->environment('testing') ||
            DB::connection()->getDriverName() !== 'sqlite' ||
            DB::connection()->getDatabaseName() !== ':memory:'
        ) {
            throw new \RuntimeException(
                'Testing requires an in-memory SQLite database.'
            );
        }
    }

    /**
     * Generate valid sample report data.
     */
    private function validReportData(): array
    {
        return [
            'username' => 'Test User',
            'category' => 'Needs Help',
            'description' => 'An injured kitten requires assistance.',
            'location' => 'UiTM Shah Alam, Selangor',
            'latitude' => 3.0699,
            'longitude' => 101.5037,
            'device_info' => 'Android Test Device'
        ];
    }

    /**
     * Test 01 - Retrieve all reports.
     */
    public function test_can_retrieve_all_reports(): void
    {
        Report::create($this->validReportData());

        Report::create(array_merge(
            $this->validReportData(),
            [
                'username' => 'Second User',
                'category' => 'Feeding Spot'
            ]
        ));

        $response = $this->getJson('/api/reports');

        $response
            ->assertStatus(200)
            ->assertJson([
                'success' => true,
                'total' => 2
            ])
            ->assertJsonCount(2, 'data')
            ->assertJsonStructure([
                'success',
                'message',
                'total',
                'data' => [
                    '*' => [
                        'id',
                        'username',
                        'category',
                        'description',
                        'location',
                        'latitude',
                        'longitude',
                        'created_at'
                    ]
                ]
            ]);
    }

    /**
     * Test 02 - Retrieve a specific report.
     */
    public function test_can_retrieve_specific_report(): void
    {
        $report = Report::create(
            $this->validReportData()
        );

        $response = $this->getJson(
            '/api/reports/' . $report->id
        );

        $response
            ->assertStatus(200)
            ->assertJsonPath('success', true)
            ->assertJsonPath('data.id', $report->id)
            ->assertJsonPath('data.username', 'Test User')
            ->assertJsonPath('data.category', 'Needs Help');
    }

    /**
     * Test 03 - Submit a valid animal report.
     */
    public function test_can_submit_valid_report(): void
    {
        $data = $this->validReportData();

        $response = $this->postJson(
            '/api/reports',
            $data
        );

        $response
            ->assertStatus(201)
            ->assertJson([
                'success' => true,
                'message' => 'Animal report submitted successfully.'
            ])
            ->assertJsonPath('data.username', 'Test User')
            ->assertJsonPath('data.category', 'Needs Help');

        $this->assertDatabaseHas('reports', $data);

        $this->assertDatabaseCount('reports', 1);
    }

    /**
     * Test 04 - Reject missing username.
     */
    public function test_rejects_missing_username(): void
    {
        $data = $this->validReportData();

        unset($data['username']);

        $response = $this->postJson(
            '/api/reports',
            $data
        );

        $response
            ->assertStatus(422)
            ->assertJsonValidationErrors(['username']);

        $this->assertDatabaseCount('reports', 0);
    }

    /**
     * Test 05 - Reject invalid report category.
     */
    public function test_rejects_invalid_category(): void
    {
        $data = $this->validReportData();

        $data['category'] = 'Invalid Category';

        $response = $this->postJson(
            '/api/reports',
            $data
        );

        $response
            ->assertStatus(422)
            ->assertJsonValidationErrors(['category']);

        $this->assertDatabaseCount('reports', 0);
    }

    /**
     * Test 06 - Reject invalid latitude.
     */
    public function test_rejects_invalid_latitude(): void
    {
        $data = $this->validReportData();

        $data['latitude'] = 95.1234;

        $response = $this->postJson(
            '/api/reports',
            $data
        );

        $response
            ->assertStatus(422)
            ->assertJsonValidationErrors(['latitude']);

        $this->assertDatabaseCount('reports', 0);
    }

    /**
     * Test 07 - Reject invalid longitude.
     */
    public function test_rejects_invalid_longitude(): void
    {
        $data = $this->validReportData();

        $data['longitude'] = 185.5678;

        $response = $this->postJson(
            '/api/reports',
            $data
        );

        $response
            ->assertStatus(422)
            ->assertJsonValidationErrors(['longitude']);

        $this->assertDatabaseCount('reports', 0);
    }

    /**
     * Test 08 - Reject missing description.
     */
    public function test_rejects_missing_description(): void
    {
        $data = $this->validReportData();

        unset($data['description']);

        $response = $this->postJson(
            '/api/reports',
            $data
        );

        $response
            ->assertStatus(422)
            ->assertJsonValidationErrors(['description']);

        $this->assertDatabaseCount('reports', 0);
    }

    /**
     * Test 09 - Reject missing device information.
     */
    public function test_rejects_missing_device_information(): void
    {
        $data = $this->validReportData();

        unset($data['device_info']);

        $response = $this->postJson(
            '/api/reports',
            $data
        );

        $response
            ->assertStatus(422)
            ->assertJsonValidationErrors(['device_info']);

        $this->assertDatabaseCount('reports', 0);
    }

    /**
     * Test 10 - Return 404 for a nonexistent report.
     */
    public function test_returns_404_for_nonexistent_report(): void
    {
        $response = $this->getJson(
            '/api/reports/99999'
        );

        $response->assertStatus(404);
    }

    /**
     * Test 11 - Hide device information from API responses.
     */
    public function test_device_information_is_hidden_from_api(): void
    {
        $report = Report::create(
            $this->validReportData()
        );

        $this->getJson('/api/reports')
            ->assertStatus(200)
            ->assertJsonCount(1, 'data')
            ->assertJsonMissingPath('data.0.device_info');

        $this->getJson('/api/reports/' . $report->id)
            ->assertStatus(200)
            ->assertJsonMissingPath('data.device_info');

        $this->postJson(
            '/api/reports',
            $this->validReportData()
        )
            ->assertStatus(201)
            ->assertJsonMissingPath('data.device_info');
    }

    /**
     * Test 12 - Verify the web dashboard displays reports.
     */
    public function test_web_dashboard_displays_reports(): void
    {
        $data = $this->validReportData();

        Report::create($data);

        $response = $this->get('/');

        $response
            ->assertStatus(200)
            ->assertViewIs('dashboard')
            ->assertSee('Community Board')
            ->assertSee('Test User')
            ->assertSee('Needs Help')
            ->assertSee('UiTM Shah Alam, Selangor')
            ->assertSee('Android Test Device')
            ->assertSee('An injured kitten requires assistance.')
            ->assertSee('3.0699')
            ->assertSee('101.5037')
            ->assertSee('View Details');
    }
}