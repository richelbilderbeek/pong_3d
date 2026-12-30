import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.junit.Test;

import ddf.minim.AudioEffect;
import ddf.minim.AudioListener;
import ddf.minim.AudioPlayer;
import ddf.minim.spi.AudioOut;
import ddf.minim.spi.AudioStream;

import processing.core.PApplet;
import processing.core.PConstants;
import processing.core.PImage;

/// The test of each requirement of Pong 3D, see docs/requirements.md
public class pong_3d_test
{
  private static final String TEST_FILE = "tests/pong_3d_test.java";
  private static final String REPO_URL = "https://github.com/richelbilderbeek/pong_3d";

  /// The requirements that cannot be tested by code, for example because these are
  /// a matter of taste. These have another kind of proof, such as a screenshot
  private static final Set<String> UNTESTABLE_REQUIREMENTS = Set.of("R2.4");

  /// A row in a table of requirements
  private record requirement(String id, String text, String status, String proof) {}

  // Reading files

  private static String read(final String filename) throws IOException
  {
    return Files.readString(Path.of(filename));
  }

  /// All first captures of a regular expression in a text
  private static List<String> find_all(final String text, final String pattern)
  {
    final List<String> found = new ArrayList<>();
    final Matcher matcher = Pattern.compile(pattern, Pattern.MULTILINE).matcher(text);
    while (matcher.find()) found.add(matcher.group(1));
    return found;
  }

  private static List<requirement> read_requirements() throws IOException
  {
    final List<requirement> requirements = new ArrayList<>();
    final Matcher row = Pattern.compile(
      "^\\| (R\\d\\S*) \\| (.*) \\| ([^|]*) \\| ([^|]*) \\|$", Pattern.MULTILINE
    ).matcher(read("docs/requirements.md"));
    while (row.find())
    {
      requirements.add(new requirement(row.group(1), row.group(2), row.group(3), row.group(4)));
    }
    return requirements;
  }

  /// The section headings, without '## '
  private static List<String> read_headings() throws IOException
  {
    return find_all(read("docs/requirements.md"), "^## (.*)$");
  }

  /// The number of the line at which each requirement is tested.
  private static TreeMap<String, List<Integer>> find_requirement_tests() throws IOException
  {
    final TreeMap<String, List<Integer>> tests = new TreeMap<>();
    final Pattern documentation = Pattern.compile("^ */// Tests (R[\\d.]*\\d): .*");
    int line_number = 0;
    for (final String line: read(TEST_FILE).split("\n"))
    {
      ++line_number;
      final Matcher matcher = documentation.matcher(line);
      if (matcher.matches())
      {
        tests.computeIfAbsent(matcher.group(1), id -> new ArrayList<>()).add(line_number);
      }
    }
    return tests;
  }

  private static void assert_contains(final String filename, final String... texts) throws IOException
  {
    for (final String text: texts)
    {
      assertTrue("No '" + text + "' in " + filename, read(filename).contains(text));
    }
  }

  // Playing the game

  private static final int BLACK = 0xff000000;

  private static void press(final pong_3d g, final char key)
  {
    g.key = key;
    g.keyCode = key;
    g.keyPressed();
  }

  private static void press_arrow(final pong_3d g, final int key_code)
  {
    g.key = PConstants.CODED;
    g.keyCode = key_code;
    g.keyPressed();
  }

  private static int count_pixels(final PImage image, final int color)
  {
    image.loadPixels();
    return (int)Arrays.stream(image.pixels).filter(p -> p == color).count();
  }

  /// Something that happens in the game, while it is shown on the screen
  private static class recorder extends pong_3d
  {
    /// The angles of the arena at which a screenshot is made
    static final int N_ANGLES = 60;
    final List<PImage> m_images = new ArrayList<>();
    volatile boolean m_is_done = false;

    @Override public void draw()
    {
      final int i = frameCount - 1;
      if (m_is_done) return;
      // The last screenshot is the same as the first, except for the score
      hoek_z = i < N_ANGLES ? i * 0.9f : 0.0f;
      score1 = i < N_ANGLES ? 0 : 7;
      super.draw();
      m_images.add(get());
      m_is_done = i == N_ANGLES;
    }
  }

  private static recorder m_recorder = null;

  /// Get screenshots of the game on the screen
  private static recorder get_recorder() throws InterruptedException
  {
    if (m_recorder != null) return m_recorder;
    m_recorder = new recorder();
    PApplet.runSketch(new String[] { "pong_3d" }, m_recorder);
    final long timeout = System.nanoTime() + 120_000_000_000L;
    while (!m_recorder.m_is_done && System.nanoTime() < timeout) Thread.sleep(10);
    assertTrue(m_recorder.m_is_done);
    m_recorder.noLoop();
    return m_recorder;
  }

  /// Counts how often music is played
  private static class counting_player extends AudioPlayer
  {
    int m_n_played = 0;
    counting_player() { super(null, new no_output()); }
    @Override public void play() { ++m_n_played; }
  }

  /// A computer without sound
  private static class no_output implements AudioOut
  {
    @Override public void open() {}
    @Override public void close() {}
    @Override public javax.sound.sampled.Control[] getControls() { return new javax.sound.sampled.Control[0]; }
    @Override public javax.sound.sampled.AudioFormat getFormat() { return new javax.sound.sampled.AudioFormat(44100.0f, 16, 2, true, false); }
    @Override public int bufferSize() { return 1024; }
    @Override public void setAudioStream(final AudioStream stream) {}
    @Override @SuppressWarnings("deprecation") public void setAudioSignal(final ddf.minim.AudioSignal signal) {}
    @Override @SuppressWarnings("deprecation") public void setAudioEffect(final AudioEffect effect) {}
    @Override public void setAudioListener(final AudioListener listener) {}
  }

  /// Move the ball and the players, without drawing these
  private static void move(final pong_3d g, final int n_steps)
  {
    for (int i = 0; i != n_steps; ++i)
    {
      g.player_1.move();
      g.player_2.move();
      g.bal.move();
      g.bal.check_collision(g.player_1);
      g.bal.check_collision(g.player_2);
    }
  }

  // Tests

  /// Tests R1.1: All requirements are kept in `docs/requirements.md`, in a table for each section
  @Test
  public void requirements_are_in_a_table_per_section() throws IOException
  {
    assertFalse(read_requirements().isEmpty());
    assertEquals(read_headings().size(), find_all(read("docs/requirements.md"), "^(\\| ID \\|.*)$").size());
  }

  /// Tests R1.1.1: A table of requirements has the columns 'ID' (such as `R1.1`), 'Requirement' (its text), 'Status' and 'Proof'
  @Test
  public void requirements_tables_have_the_same_columns() throws IOException
  {
    for (final String header: find_all(read("docs/requirements.md"), "^(\\| ID \\|.*)$"))
    {
      assertEquals("| ID | Requirement | Status | Proof |", header);
    }
  }

  /// Tests R1.1.2: The status of a requirement is 'Done' or 'To do'
  @Test
  public void requirements_have_a_valid_status() throws IOException
  {
    for (final requirement r: read_requirements())
    {
      assertTrue(r.id(), Set.of("Done", "To do").contains(r.status()));
    }
  }

  /// Tests R1.1.3: The proof is a test, a screenshot or a GitHub issue
  @Test
  public void requirements_have_valid_proof() throws IOException
  {
    final Pattern valid = Pattern.compile(
      Pattern.quote(REPO_URL) + "/(blob/main/" + Pattern.quote(TEST_FILE) + "#L\\d+|issues/\\d+)|screenshots/\\w+\\.png"
    );
    for (final requirement r: read_requirements())
    {
      final List<String> links = find_all(r.proof(), "\\[\\d+\\]\\(([^)]*)\\)");
      assertFalse(r.id(), links.isEmpty());
      for (final String link: links)
      {
        assertTrue(r.id(), valid.matcher(link).matches());
        if (link.endsWith(".png")) assertTrue(link, Files.exists(Path.of("docs", link)));
      }
    }
  }

  /// Tests R1.1.4: The pieces of proof are numbered, e.g. '1, 2, 3'
  @Test
  public void requirements_proof_is_numbered() throws IOException
  {
    for (final requirement r: read_requirements())
    {
      int expected = 0;
      for (final String number: find_all(r.proof(), "\\[([^\\]]*)\\]"))
      {
        assertEquals(r.id(), String.valueOf(++expected), number);
      }
    }
  }

  /// Tests R1.1.5: The proof for a requirement with the 'To do' status always links to a GitHub issue
  @Test
  public void requirements_to_do_have_an_issue() throws IOException
  {
    for (final requirement r: read_requirements())
    {
      assertTrue(r.id(), r.status().equals("Done") || r.proof().contains("/issues/"));
    }
  }

  /// Tests R1.2: Each requirement has a number, `Ra.b` or `Ra.b.c`
  @Test
  public void requirements_have_a_number() throws IOException
  {
    for (final requirement r: read_requirements())
    {
      assertTrue(r.id(), r.id().matches("R\\d+\\.\\d+(\\.\\d+)?"));
    }
  }

  /// Tests R1.2.1: Each requirement that is done, and can be tested by code, is tested by one test
  @Test
  public void requirements_are_tested_by_one_test() throws IOException
  {
    final TreeMap<String, List<Integer>> tests = find_requirement_tests();
    final Set<String> ids = new HashSet<>();
    for (final requirement r: read_requirements())
    {
      ids.add(r.id());
      if (!r.status().equals("Done")) continue;
      final int n_tests = UNTESTABLE_REQUIREMENTS.contains(r.id()) ? 0 : 1;
      assertEquals(r.id(), n_tests, tests.getOrDefault(r.id(), List.of()).size());
    }
    for (final String id: tests.keySet()) assertTrue(id, ids.contains(id));
  }

  /// Tests R1.3: The sections, requirements and their parts are numbered successively
  @Test
  public void requirements_are_numbered_successively() throws IOException
  {
    int section = 0;
    int place = 0;
    int part = 0;
    for (final String line: read("docs/requirements.md").split("\n"))
    {
      if (line.startsWith("## "))
      {
        ++section;
        place = 0;
        assertTrue(line, line.startsWith("## " + section + ". "));
      }
      final List<String> ids = find_all(line, "^\\| (R\\d\\S*) \\|");
      if (ids.isEmpty()) continue;
      final boolean is_part = ids.get(0).chars().filter(c -> c == '.').count() == 2;
      part = is_part ? part + 1 : 0;
      if (!is_part) ++place;
      assertEquals("R" + section + "." + place + (is_part ? "." + part : ""), ids.get(0));
    }
  }

  /// Tests R1.4: When a requirement mentions another section, it links to that section
  @Test
  public void requirements_link_to_other_sections() throws IOException
  {
    final List<String> anchors = read_headings().stream()
      .map(h -> h.toLowerCase().replaceAll("[^a-z0-9 ]", "").replace(' ', '-'))
      .collect(Collectors.toList());
    for (final requirement r: read_requirements())
    {
      for (final String anchor: find_all(r.text(), "\\]\\(#([^)]*)\\)"))
      {
        assertTrue(r.id() + ": " + anchor, anchors.contains(anchor));
      }
      final String without_links = r.text().toLowerCase().replaceAll("\\[[^\\]]*\\]\\(#[^)]*\\)", "");
      assertTrue(r.id(), r.id().startsWith("R4.") || !without_links.contains("the screen"));
      assertTrue(r.id(), r.id().startsWith("R8.") || !without_links.contains("the website"));
    }
  }

  /// Tests R2.1: Pong 3D is Pong in 3D, for two players
  @Test
  public void game_is_pong_in_3d() throws IOException
  {
    assert_contains("docs/README.md", "Pong 3D is Pong in 3D, for two players");
  }

  /// Tests R2.2: The goal is to get the ball past the other player
  @Test
  public void goal_is_to_get_the_ball_past_the_other()
  {
    final pong_3d g = new pong_3d();
    // The right player is not there
    g.player_2.set_y(200.0f);
    while (g.bal.m_velocity.x > 0.0f) move(g, 1);
    assertEquals(1, g.score1);
    assertEquals(0, g.score2);
  }

  /// Tests R2.3: The left player uses W and S, the right player uses the up and down arrow keys
  @Test
  public void game_is_played_with_the_keyboard()
  {
    final pong_3d g = new pong_3d();
    press(g, 'w');
    press(g, 'W');
    assertEquals(-2.0f, g.player_1.m_velocity.y, 0.0f);
    press(g, 's');
    press(g, 'S');
    assertEquals(0.0f, g.player_1.m_velocity.y, 0.0f);
    press_arrow(g, PConstants.UP);
    assertEquals(-1.0f, g.player_2.m_velocity.y, 0.0f);
    press_arrow(g, PConstants.DOWN);
    assertEquals(0.0f, g.player_2.m_velocity.y, 0.0f);
    // Other keys do nothing
    press_arrow(g, PConstants.LEFT);
    press(g, 'x');
    assertEquals(0.0f, g.player_1.m_velocity.y, 0.0f);
    assertEquals(0.0f, g.player_2.m_velocity.y, 0.0f);
  }

  /// Tests R2.5: The game was made for an arcade machine, together with Carmen IJsebaart
  @Test
  public void makers_are_acknowledged() throws IOException
  {
    assert_contains("docs/README.md", "Machine building: Carmen IJsebaart", "Processing coding: Richel Bilderbeek", "screenshots/Machine5.jpg");
  }

  /// Tests R3.1: The ball starts in the middle and moves to the right
  @Test
  public void ball_starts_in_the_middle()
  {
    final pong_3d g = new pong_3d();
    assertEquals(0.0f, g.bal.m_position.x, 0.0f);
    assertEquals(0.0f, g.bal.m_position.y, 0.0f);
    move(g, 10);
    assertEquals(50.0f, g.bal.m_position.x, 0.001f);
  }

  /// Tests R3.2: Pressing a key changes the speed of a player
  @Test
  public void keys_change_the_speed()
  {
    final pong_3d g = new pong_3d();
    press(g, 's');
    press(g, 's');
    press_arrow(g, PConstants.UP);
    move(g, 10);
    assertEquals(20.0f, g.player_1.m_position.y, 0.001f);
    assertEquals(-10.0f, g.player_2.m_position.y, 0.001f);
  }

  /// Tests R3.3: The ball and the players bounce at the top and bottom
  @Test
  public void ball_and_players_bounce()
  {
    final pong_3d g = new pong_3d();
    for (final pong_3d.Ball ball: List.of(g.player_1, g.player_2, g.bal))
    {
      ball.m_velocity.x = 0.0f;
      for (final float direction: new float[] { -1.0f, 1.0f })
      {
        ball.set_y(0.0f);
        ball.m_velocity.y = 10.0f * direction;
        while (ball.m_velocity.y == 10.0f * direction) ball.move();
        assertEquals(-10.0f * direction, ball.m_velocity.y, 0.0f);
        assertTrue(Math.abs(ball.m_position.y) <= 210.0f);
      }
    }
  }

  /// Tests R3.4: The ball bounces on a player. Its new direction depends on where it hits the player
  @Test
  public void ball_bounces_on_a_player()
  {
    for (final float y: new float[] { -40.0f, 0.0f, 40.0f })
    {
      final pong_3d g = new pong_3d();
      g.bal.m_velocity.y = 0.0f;
      g.player_2.set_y(y);
      while (g.bal.m_velocity.x > 0.0f) move(g, 1);
      assertEquals(0, g.score1);
      // Hitting it above its middle lets the ball go up
      assertEquals(-Math.signum(y), Math.signum(Math.round(g.bal.m_velocity.y)), 0.0f);
      // The speed remains the same
      assertEquals(5.0f, g.bal.m_velocity.mag(), 0.001f);
    }
  }

  /// Tests R3.5: When the ball passes a player, the other player gets a point and the ball bounces back
  @Test
  public void passing_gives_a_point()
  {
    final pong_3d g = new pong_3d();
    g.player_1.set_y(200.0f);
    g.player_2.set_y(200.0f);
    g.bal.m_velocity.y = 0.0f;
    while (g.bal.m_velocity.x > 0.0f) move(g, 1);
    assertEquals(1, g.score1);
    while (g.bal.m_velocity.x < 0.0f) move(g, 1);
    assertEquals(1, g.score2);
    assertEquals(1, g.score1);
  }

  /// Tests R3.6: On the machine, the players turn a knob: its Arduino sends the places of the players
  @Test
  public void machine_sends_the_places() throws IOException
  {
    final pong_3d g = new pong_3d();
    // The first bytes can be from an earlier message
    for (final int value: new int[] { 128, 0, 1, 255 }) g.process_byte(value);
    assertEquals(-250.0f, g.player_1.m_position.y, 0.01f);
    assertEquals(250.0f, g.player_2.m_position.y, 0.01f);
    for (final int value: new int[] { 0, 128, 128, 1, 0 }) g.process_byte(value);
    assertEquals(0.0f, g.player_1.m_position.y, 0.01f);
    assertEquals(0.0f, g.player_2.m_position.y, 0.01f);
    // The Arduino sends the same
    assert_contains("Arduino/pong_3d/pong_3d.ino", "Serial.write(0);",
      "Serial.write(map(analogRead(A0), 0, 1023, 1, 255));", "Serial.write(map(analogRead(A1), 0, 1023, 1, 255));");
    assert_contains("test.sh", "s/standalone = true/standalone = false/");
  }

  /// Tests R4.1: The desktop version is full-screen
  @Test
  public void game_is_full_screen() throws InterruptedException
  {
    final recorder g = get_recorder();
    assertEquals(g.displayWidth, g.width);
    assertEquals(g.displayHeight, g.height);
  }

  /// Tests R4.2: The arena slowly rotates in 3D and always fits on the screen
  @Test
  public void arena_rotates() throws InterruptedException
  {
    PImage previous = null;
    for (final PImage image: get_recorder().m_images)
    {
      image.loadPixels();
      final int n_black = count_pixels(image, BLACK);
      assertTrue(n_black > image.pixels.length / 2 && n_black < image.pixels.length);
      for (int x = 0; x != image.width; ++x)
      {
        assertEquals(BLACK, image.get(x, 0));
        assertEquals(BLACK, image.get(x, image.height - 1));
      }
      for (int y = 0; y != image.height; ++y)
      {
        assertEquals(BLACK, image.get(0, y));
        assertEquals(BLACK, image.get(image.width - 1, y));
      }
      if (previous != null) assertFalse(Arrays.equals(previous.pixels, image.pixels));
      previous = image;
    }
    // Also when the screen is high
    final pong_3d g = new pong_3d();
    g.width = 500;
    g.height = 1000;
    assertTrue(g.get_arena_z() < 0.0f);
    assertEquals(0.001f, g.speed_z, 0.0f);
  }

  /// Tests R4.3: A red, a green and a blue light move around the arena
  @Test
  public void lights_move() throws InterruptedException
  {
    final Set<String> colors = new HashSet<>();
    for (final PImage image: get_recorder().m_images)
    {
      image.loadPixels();
      for (final int pixel: image.pixels)
      {
        final int red = (pixel >> 16) & 0xff;
        final int green = (pixel >> 8) & 0xff;
        final int blue = pixel & 0xff;
        if (red > 100 && green + blue < 50) colors.add("red");
        if (green > 100 && red + blue < 50) colors.add("green");
        if (blue > 100 && red + green < 50) colors.add("blue");
      }
    }
    assertEquals(Set.of("red", "green", "blue"), colors);
  }

  /// Tests R4.4: The scores are shown in the middle
  @Test
  public void scores_are_shown() throws InterruptedException, IOException
  {
    final List<PImage> images = get_recorder().m_images;
    final PImage first = images.get(0);
    final PImage last = images.get(images.size() - 1);
    // Only the left score differs, left of the middle. The ball has moved
    int n_different = 0;
    for (int x = first.width / 3; x != first.width / 2; ++x)
    {
      for (int y = first.height / 3; y != 2 * first.height / 3; ++y) if (first.get(x, y) != last.get(x, y)) ++n_different;
    }
    assertTrue(n_different > 50);
    assert_contains("pong_3d.pde", "text(score1, -text_size, text_size / 2);", "text(score2,  text_size, text_size / 2);");
  }

  /// Tests R4.5: The desktop version plays the song 'Eddie's Twister', which is in the public domain
  @Test
  public void game_plays_music() throws IOException
  {
    final counting_player player = new counting_player();
    final pong_3d g = new pong_3d();
    g.play_music(player);
    assertEquals(1, player.m_n_played);
    assert_contains("pong_3d.pde", "minim.loadFile(\"EddiesTwister.mp3\")");
    assert_contains("build.sh", "data/EddiesTwister.mp3");
    assertTrue(Files.exists(Path.of("data/EddiesTwister.mp3")));
    assert_contains("docs/README.md", "Performed by Ed Lang", "License: Public Domain");
    assert_contains("debian/copyright", "Files: data/EddiesTwister.mp3");
  }

  /// Tests R4.6: On a computer without sound, the game can still be played
  @Test
  public void game_can_be_played_without_sound() throws InterruptedException
  {
    // This does nothing
    new pong_3d().play_music(null);
    assertTrue(get_recorder().m_images.size() > 1);
  }

  /// Tests R4.7: All that can be seen is drawn by the game itself
  @Test
  public void game_has_no_images() throws IOException
  {
    assertFalse(read("pong_3d.pde").contains("loadImage"));
    // Only music
    try (var files = Files.list(Path.of("data")))
    {
      assertTrue(files.allMatch(f -> f.toString().endsWith(".mp3")));
    }
  }

  /// Tests R5.1: The code is at <https://github.com/richelbilderbeek/pong_3d>
  @Test
  public void code_is_on_github() throws IOException
  {
    assert_contains("zensical.toml", "repo_url = \"" + REPO_URL + "\"");
  }

  /// Tests R5.2: Written in Processing 4
  @Test
  public void code_is_processing_4() throws IOException
  {
    assertTrue(PApplet.class.isAssignableFrom(pong_3d.class));
    assert_contains("build.sh", "./processing-4.3/processing-java", "pong_3d.pde");
  }

  /// Tests R5.3: The browser version is the same code, run by Processing.js
  @Test
  public void browser_version_is_the_same_code() throws IOException
  {
    assert_contains("scripts/add_game_to_website.sh", "cp pong_3d.pde docs/game/");
    assert_contains("docs/game/pong_3d.html", "processing.min.js", "fetch(\"pong_3d.pde\")");
    assert_contains(".github/workflows/create_zensical_website.yaml", "run: ./scripts/add_game_to_website.sh");
  }

  /// Tests R5.4: The game is free software, with the GPL 3.0 license
  @Test
  public void license_is_gpl3() throws IOException
  {
    assert_contains("LICENSE", "GNU GENERAL PUBLIC LICENSE", "Version 3");
  }

  /// Tests R5.5: Pong 3D has a 100% code coverage
  @Test
  public void code_coverage_is_complete() throws IOException
  {
    // This fails if the code coverage is below 100%
    assert_contains("test.sh", "java -cp \"build/tests:${jacoco}\" coverage_report", "pong_3d.pde");
    assert_contains(".github/workflows/check_build.yaml", "./test.sh");
    // There is no other code to measure
    try (var files = Files.list(Path.of(".")))
    {
      assertEquals(1, files.filter(f -> f.toString().endsWith(".pde")).count());
    }
  }

  /// Tests R5.6: The proof of a requirement that is tested by code is a direct link to its test
  @Test
  public void requirements_link_to_their_test() throws IOException
  {
    final TreeMap<String, List<Integer>> tests = find_requirement_tests();
    for (final requirement r: read_requirements())
    {
      if (!r.status().equals("Done") || UNTESTABLE_REQUIREMENTS.contains(r.id())) continue;
      // If this fails, run 'scripts/update_requirements_proof.py'
      final String link = REPO_URL + "/blob/main/" + TEST_FILE + "#L" + tests.get(r.id()).get(0) + ")";
      assertTrue(r.id(), r.proof().contains(link));
    }
  }

  /// Tests R6.1: The game is cross-platform: it runs on Linux and Windows
  @Test
  public void game_runs_on_linux_and_windows() throws IOException
  {
    assert_contains(".github/workflows/build_game.yaml", "build_linux:", "build_windows:");
  }

  /// Tests R6.2: The Windows version can be downloaded and runs without installing Java or Processing
  @Test
  public void windows_version_is_self_contained() throws IOException
  {
    assert_contains("docs/README.md", "pong_3d_windows.zip");
    assert_contains(".github/workflows/build_game.yaml", "keep running without Java or Processing being installed");
  }

  /// Tests R6.3: The game can be played in a web browser
  @Test
  public void game_can_be_played_in_a_browser() throws IOException
  {
    assert_contains("docs/play.md", "src=\"game/pong_3d.html\"");
    assert_contains(".github/workflows/create_zensical_website.yaml", "run: ./scripts/add_game_to_website.sh");
  }

  /// Tests R6.4: The game can be played on itch.io
  @Test
  public void game_is_on_itch() throws IOException
  {
    assert_contains("docs/README.md", "https://richelbilderbeek.itch.io/pong3d");
  }

  /// Tests R6.5: Every change to the game is uploaded to itch.io automatically
  @Test
  public void game_is_uploaded_to_itch() throws IOException
  {
    assert_contains(".github/workflows/release_itch.yaml", "- pong_3d.pde", "butler push");
  }

  /// Tests R6.6: The game can be downloaded as a Debian package
  @Test
  public void game_is_a_debian_package() throws IOException
  {
    assert_contains("docs/README.md", "https://richelbilderbeek.github.io/pong_3d/pong_3d.deb");
    assert_contains("debian/control", "Package: pong-3d");
    assert_contains(".github/workflows/create_zensical_website.yaml", "name: pong_3d_debian");
  }

  /// Tests R7.1: A CI script checks that the game builds and that its tests pass
  @Test
  public void ci_builds_and_tests() throws IOException
  {
    assert_contains(".github/workflows/check_build.yaml", "run: ./test.sh");
    assert_contains("test.sh", "./build.sh", "org.junit.runner.JUnitCore pong_3d_test");
  }

  /// Tests R7.2: A CI script checks that the code coverage is 100%
  @Test
  public void ci_checks_coverage() throws IOException
  {
    assert_contains(".github/workflows/check_build.yaml", "fail if a test fails or if the code coverage is below 100%");
  }

  /// Tests R7.3: A CI script checks that the desktop versions start and keep running
  @Test
  public void ci_starts_the_desktop_versions() throws IOException
  {
    final String script = read(".github/workflows/build_game.yaml");
    assertEquals(2, find_all(script, "(The game must start and keep running)").size());
  }

  /// Tests R7.4: A CI script checks that the browser version works, by playing it in a browser
  @Test
  public void ci_plays_the_browser_version() throws IOException
  {
    assert_contains(".github/workflows/build_game.yaml", "python scripts/test_play_page.py");
  }

  /// Tests R7.5: A CI script checks the style of all Markdown files
  @Test
  public void ci_checks_markdown() throws IOException
  {
    assert_contains(".github/workflows/check_markdown.yaml", "markdownlint");
  }

  /// Tests R7.6: A CI script checks the spelling of all Markdown files
  @Test
  public void ci_checks_spelling() throws IOException
  {
    assert_contains(".github/workflows/check_spelling.yaml", "pyspelling");
  }

  /// Tests R7.7: A CI script checks for broken links
  @Test
  public void ci_checks_links() throws IOException
  {
    assert_contains(".github/workflows/check_links.yaml", "link-check");
  }

  /// Tests R7.8: A CI script checks that the Debian package installs, runs and uninstalls
  @Test
  public void ci_checks_the_debian_package() throws IOException
  {
    assert_contains(".github/workflows/build_game.yaml", "\"debian:13\"", "\"ubuntu:24.04\"",
      "The package must install", "The installed game must run on a screen", "The package must uninstall");
  }

  /// Tests R7.9: The game's code coverage is displayed as a badge in the root `README.md` file
  @Test
  public void readme_shows_code_coverage_badge() throws IOException
  {
    final String readme = read("README.md");
    assertTrue(readme.contains("codecov.io/gh/richelbilderbeek/"));
    assertTrue(readme.contains("badge.svg"));
  }

  /// Tests R8.1: There is a Zensical website about the game, that is updated by a CI script
  @Test
  public void website_is_updated_by_ci() throws IOException
  {
    assert_contains(".github/workflows/create_zensical_website.yaml", "zensical build", "actions/deploy-pages");
  }

  /// Tests R8.2: The 'Play' page has the game, playable in the browser
  @Test
  public void play_page_has_the_game() throws IOException
  {
    assert_contains("zensical.toml", "\"play.md\"");
    assert_contains("docs/play.md", "<iframe");
  }

  /// Tests R8.3: The 'Devlog' page has the posts of the devlog on itch.io, newest first
  @Test
  public void devlog_is_newest_first() throws IOException
  {
    final List<String> dates = find_all(read("docs/devlog.md"), "^(\\d{4}-\\d{2}-\\d{2})\\. ");
    assertFalse(dates.isEmpty());
    final List<String> sorted = new ArrayList<>(dates);
    sorted.sort(Collections.reverseOrder());
    assertEquals(sorted, dates);
  }

  /// Tests R8.4: The visitors of each page are counted with GoatCounter, without using cookies
  @Test
  public void visitors_are_counted() throws IOException
  {
    assert_contains("zensical.toml", "javascripts/goatcounter.js");
    assert_contains("docs/javascripts/goatcounter.js", "goatcounter.com");
  }

  /// Tests R8.5: The 'Screenshots' page shows screenshots of new features in later releases
  @Test
  public void screenshots_page_shows_new_features() throws IOException
  {
    assert_contains("zensical.toml", "{ \"Screenshots\" = \"screenshots.md\" }");
    final String page = read("docs/screenshots.md");
    assertTrue(find_all(page, "^## (Version \\d+\\.\\d+)$").size() > 1);
    // Each version says what is new and shows it
    final String[] sections = page.split("\n## ");
    for (int i = 1; i != sections.length; ++i)
    {
      assertTrue(sections[i], sections[i].contains("\nNew: "));
      final List<String> pictures = find_all(sections[i], "!\\[[^\\]]+\\]\\(([^)]+)\\)");
      assertFalse(sections[i], pictures.isEmpty());
      for (final String picture: pictures) assertTrue(picture, Files.exists(Path.of("docs", picture)));
    }
  }

  /// Tests R8.6: The website matches the theme of the game and uses in-game sprites
  @Test
  public void website_uses_in_game_sprites() throws IOException
  {
    assert_contains("zensical.toml", "\"stylesheets/pong_3d.css\"");
    assert_contains("docs/stylesheets/pong_3d.css", "url(\"../ball.svg\")");
    assert_contains("docs/stylesheets/pong_3d.css", "#ff0000", "#00ff00", "#0000ff");
    assert_contains("pong_3d.pde", "directionalLight(255, 0, 0,", "directionalLight(0, 255, 0,", "directionalLight(0, 0, 255,");
  }
}
