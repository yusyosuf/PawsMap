<?php

namespace Tests\Feature;

use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\DB;
use Tests\TestCase;

class ExampleTest extends TestCase
{
    use RefreshDatabase;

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
     * Verify dashboard behaviour when no reports exist.
     */
    public function test_dashboard_displays_empty_state(): void
    {
        $response = $this->get('/');

        $response
            ->assertStatus(200)
            ->assertSee('No reports found');
    }
}