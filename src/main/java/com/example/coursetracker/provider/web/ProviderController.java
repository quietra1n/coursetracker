package com.example.coursetracker.provider.web;

import com.example.coursetracker.common.CourseQuery;
import com.example.coursetracker.common.CourseResponse;
import com.example.coursetracker.common.Topology;
import com.example.coursetracker.common.source.CourseSource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal")
public class ProviderController {
    private final CourseSource courseSource;

    public ProviderController(CourseSource courseSource) {
        this.courseSource = courseSource;
    }

    @GetMapping("/courses")
    public CourseResponse courses(@ModelAttribute CourseQuery query) {
        return courseSource.getCourses(query);
    }

    @GetMapping("/info")
    public Topology.ProviderTopology info() {
        return courseSource.info();
    }
}
